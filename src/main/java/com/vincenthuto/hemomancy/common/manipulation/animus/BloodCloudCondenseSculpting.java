package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.entity.projectile.CloudEntityBlood;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The Blood Cloud family's heavy in the Staff's weapon grip (blood moveset, stage 3): one loadout entry brings every
 * unlocked form. A quick release lobs Blood Cloud (Pursuing Blood Cloud, once unlocked, with a creature in the
 * crosshair), each through its own cast. Held past the quick window, the hold condenses a cloud where it formed, or
 * takes over the caster's own standing lob that the look crosses, and feeds it: it never moves, widens and rains harder
 * the longer it is fed, and at full charge with Expansive unlocked swells, its pulses then paid through Expansive Blood
 * Cloud. Release bursts it. The attack button breaks it into a Sanguine Tempest where it is, once that form is unlocked.
 * Short blood ends the hold and the cloud rains out.
 *
 * <p>The hold opens on free pulses, as Blood Shot's charge does; forming and feeding are each paid once as a pulse of
 * their form ({@link PulsePrice}). It names its forms only through {@link Forms}, set from {@code ManipulationInit}.
 */
public final class BloodCloudCondenseSculpting implements VerbSculpting {
	/** The family's four registry entries: the cloud, and the Expansive, Pursuing and Tempest forms. */
	public record Forms(Supplier<? extends BloodManipulation> cloud, Supplier<? extends BloodManipulation> expansive,
			Supplier<? extends BloodManipulation> pursuing, Supplier<? extends BloodManipulation> tempest) {
	}

	private static Forms forms;

	/** Names the family's forms; called once, from {@code ManipulationInit}. */
	public static void forms(Forms set) {
		forms = set;
	}

	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.AIR);
	}

	/** It works along the look whatever is aimed at. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	/** The hold's own pulses are free; forming and feeding are paid by their forms. */
	@Override
	public double bloodPerPulse() {
		return 0.0D;
	}

	@Override
	public int cadence() {
		return BloodCloudCondenseRules.OPEN_CADENCE;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean presentsCast() {
		return false;
	}

	@Override
	public boolean drawsOwnStream() {
		return true;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, BloodCloudCondenseRules.PACE);
	}

	@Override
	public boolean takesAccent() {
		return true;
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		BloodCloudCondensers.open(player);
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
	}

	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		BloodCloudCondensers.Condense condense = BloodCloudCondensers.get(player);
		if (condense == null) return;
		condense.ticks++;
		if (!condense.formed()) {
			if (BloodCloudCondenseRules.formsAt(condense.ticks) && !form(player, condense)) quit(player);
			return;
		}
		if (condense.cloud.isRemoved() || !condense.cloud.condensed()) {
			BloodCloudCondensers.take(player);
			player.stopUsingItem();
			return;
		}
		feed(player, condense);
	}

	/**
	 * Let go: a hold short of the quick window lobs the cloud through its cast (only a real release: the Staff still
	 * held as a weapon and the caster alive); a condensed cloud bursts. Any other end rains the cloud out too.
	 */
	@Override
	public void end(ServerPlayer player, boolean released) {
		BloodCloudCondensers.Condense condense = BloodCloudCondensers.take(player);
		if (condense == null) return;
		if (condense.formed()) {
			BloodCloudCondensers.rainOut(condense);
			return;
		}
		if (!released || !player.isAlive() || !Moveset.weaponGrip(player)
				|| !BloodCloudCondenseRules.quickRelease(condense.ticks)) return;
		lob(player);
	}

	/** The accent: the condensed cloud breaks into a Sanguine Tempest where it is, paid through the Tempest. */
	@Override
	public boolean accent(ServerPlayer player) {
		BloodCloudCondensers.Condense condense = BloodCloudCondensers.get(player);
		BloodManipulation tempest = form(Forms::tempest);
		if (condense == null || !condense.formed() || condense.cloud.isRemoved() || tempest == null
				|| !Moveset.knows(player, tempest) || tempest.isOnCooldown(player)) return false;
		if (PulsePrice.pay(player, tempest, tempest.getCost(), BloodCloudCondenseRules.TEMPEST_PRICE_CADENCE, 1).isEmpty()) {
			return false;
		}
		condense.cloud.becomeTempest(BloodCloudCondenseRules.TEMPEST_RADIUS, BloodCloudCondenseRules.TEMPEST_TICKS);
		tempest.restartCooldown(player);
		BloodCloudCondensers.take(player);
		player.stopUsingItem();
		return true;
	}

	/** The quick release: Pursuing Blood Cloud's cast on a creature in the crosshair once unlocked, else Blood Cloud's. */
	private static void lob(ServerPlayer player) {
		BloodManipulation cloud = form(Forms::cloud);
		BloodManipulation pursuing = form(Forms::pursuing);
		boolean aimed = ManipulationCombatHelper.aimedTarget(player, player.level(), BloodCloudCondenseRules.PURSUE_RANGE,
				BloodCloudCondenseRules.PURSUE_AIM_DOT) != null;
		BloodManipulation chosen = pursuing != null && !pursuing.isOnCooldown(player)
				&& BloodCloudCondenseRules.pursues(Moveset.knows(player, pursuing), aimed) ? pursuing : cloud;
		if (chosen == null) return;
		chosen.tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(), 0.0F);
	}

	/**
	 * The hold condenses: the caster's own standing lob crossed by the look is taken over for nothing; otherwise a new
	 * cloud forms above the aimed block, paid through Blood Cloud. False when it could not be paid or placed.
	 */
	private static boolean form(ServerPlayer player, BloodCloudCondensers.Condense condense) {
		BloodManipulation owner = form(Forms::cloud);
		if (owner == null) return false;
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		CloudEntityBlood lob = player.level().getEntitiesOfClass(CloudEntityBlood.class,
						player.getBoundingBox().inflate(BloodCloudCondenseRules.TAKE_OVER_RANGE),
						cloud -> cloud.isAlive() && cloud.castBy(player) && !cloud.condensed()
								&& cloud.mode() != CloudEntityBlood.Mode.TEMPEST
								&& BloodCloudCondenseRules.takesOver(eye, look, cloud.position(), cloud.radius()))
				.stream().min(Comparator.comparingDouble(cloud -> cloud.distanceToSqr(eye))).orElse(null);
		if (lob != null && lob.condense(player)) {
			condense.cloud = lob;
			lob.feed(lob.radius(), BloodCloudCondenseRules.rainInterval(0), 0);
			return true;
		}
		if (PulsePrice.pay(player, owner, BloodCloudCondenseRules.FORM_PRICE, BloodCloudCondenseRules.FORM_PRICE_CADENCE, 1)
				.isEmpty()) return false;
		ServerLevel level = player.serverLevel();
		BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.normalize().scale(BloodCloudCondenseRules.BLOCK_CLIP)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 top = null;
		if (hit.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = hit.getBlockPos();
			top = new Vec3(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
		}
		Vec3 at = BloodCloudCondenseRules.formPoint(eye, look, top);
		CloudEntityBlood cloud = new CloudEntityBlood(EntityInit.blood_cloud.get(), level, player);
		cloud.setDamageTempers(owner.getTend(), owner.getSecondaryTend());
		cloud.setDamageMultiplier((float) SkillPointHelper.getCrimsonMasteryMultiplier(player));
		cloud.configure(BloodCloudCondenseRules.FORM_RADIUS, BloodCloudCondenseRules.LIFE_TICKS, CloudEntityBlood.Mode.STATIC);
		cloud.setPos(at.x, at.y, at.z);
		if (!level.addFreshEntity(cloud) || !cloud.condense(player)) return false;
		condense.cloud = cloud;
		cloud.feed(BloodCloudCondenseRules.FORM_RADIUS, BloodCloudCondenseRules.rainInterval(0), 0);
		return true;
	}

	/**
	 * One fed tick: on each feeding pulse the cloud is paid for (by Blood Cloud, or by Expansive once swollen) and grows;
	 * at full charge with Expansive unlocked it swells; fed to its life it rains out by itself. An unpaid pulse ends the
	 * hold and the cloud rains out.
	 */
	private static void feed(ServerPlayer player, BloodCloudCondensers.Condense condense) {
		condense.fedTicks++;
		CloudEntityBlood cloud = condense.cloud;
		if (BloodCloudCondenseRules.feedDue(condense.fedTicks)) {
			BloodManipulation payer = form(condense.swollen() ? Forms::expansive : Forms::cloud);
			OptionalDouble work = payer == null ? OptionalDouble.empty()
					: PulsePrice.pay(player, payer, BloodCloudCondenseRules.feedPrice(condense.swollen()),
							BloodCloudCondenseRules.CADENCE, 1);
			if (work.isEmpty()) {
				quit(player);
				return;
			}
			condense.growth += work.getAsDouble();
			condense.quickening += work.getAsDouble() * BloodCloudCondenseRules.CADENCE;
		}
		BloodManipulation expansive = form(Forms::expansive);
		if (!condense.swollen() && BloodCloudCondenseRules.swells(condense.fedTicks,
				expansive != null && Moveset.knows(player, expansive))) {
			condense.swellStart = condense.fedTicks;
			condense.swellFrom = cloud.radius();
		}
		double radius = condense.swollen()
				? BloodCloudCondenseRules.swollen(condense.swellFrom, condense.fedTicks - condense.swellStart)
				: BloodCloudCondenseRules.radius(condense.growth);
		cloud.feed(radius, BloodCloudCondenseRules.rainInterval((int) condense.quickening), condense.fedTicks);
		if (BloodCloudCondenseRules.spent(condense.fedTicks, condense.swollen())) quit(player);
	}

	/** The hold ends here: its cloud, if any, rains out and the use stops. */
	private static void quit(ServerPlayer player) {
		BloodCloudCondensers.Condense condense = BloodCloudCondensers.take(player);
		if (condense != null) BloodCloudCondensers.rainOut(condense);
		player.stopUsingItem();
	}

	private static BloodManipulation form(Function<Forms, Supplier<? extends BloodManipulation>> which) {
		if (forms == null) return null;
		Supplier<? extends BloodManipulation> holder = which.apply(forms);
		return holder == null ? null : holder.get();
	}
}

package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The Current, the Synaptic Jolt family's heavy (blood moveset, stage 3; {@link SynapticCurrentRules} holds its
 * numbers). Held in the weapon grip, every pulse strikes the body under the aim (the root, picked afresh each pulse, so
 * the current goes wherever the aim goes) and arcs from it to up to three charged bodies round it: Disrupted, marked, or
 * live, struck by this caster's current lately. Every body it strikes is Disrupted and becomes live, so swinging the aim
 * onto a linked body roots the next pulse there and links on to the charged bodies round it. It reads marks and never
 * spends them. With no root a pulse only builds charge.
 *
 * <p>The family's forms ride its gestures, each cast through its own entry (its price, cooldown and Temper): the accent
 * grounds the charge as Activation Potential, at half strength or more; a release at full charge throws Synaptic
 * Storm from the last root. A form not unlocked, or cooling, makes its gesture a plain end of the hold.
 *
 * <p>It keeps the channel once its first pulse is paid ({@link #holdsChannel}) so its charge and accent survive the aim
 * sweeping across a crowd; the root is still the aim's, pulse by pulse. The holds, the plan priced for the next pulse
 * and each caster's live bodies are session maps, cleared through {@code TransientServerStateEvents}. It names its forms
 * only through {@link Forms}, set from {@code ManipulationInit}.
 */
public final class SynapticCurrentSculpting implements VerbSculpting {
	/** The family's three registry entries: the baseline Jolt, the accent's Activation Potential, the release's Storm. */
	public record Forms(Supplier<? extends BloodManipulation> jolt, Supplier<? extends BloodManipulation> potential,
			Supplier<? extends BloodManipulation> storm) {
	}

	private static Forms forms;

	/** Names the family's forms; called once, from {@code ManipulationInit}. */
	public static void forms(Forms set) {
		forms = set;
	}

	/** One running hold: when its first pulse was paid, and the last root it struck (-1 for none). */
	private static final class Hold {
		final long start;
		int lastRoot = -1;

		Hold(long start) {
			this.start = start;
		}
	}

	/** One pulse's bodies, read while it was priced. */
	private record Plan(@Nullable LivingEntity root, List<LivingEntity> links) {
	}

	private static final Map<UUID, Hold> HOLDS = new HashMap<>();
	private static final Map<UUID, Plan> PRICED = new HashMap<>();
	/** Caster to body id to the game tick that caster's current last struck it. */
	private static final Map<UUID, Map<Integer, Long>> LIVE = new HashMap<>();
	/** How long a web cue lives: struck, linked, held dim and frayed before the next pulse re-strings it. */
	public static final int WEB_CUE_TICKS = SynapticCurrentRules.CADENCE;

	@Override
	public Set<VerbTargetKind> wants() {
		return Set.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.FLUID, VerbTargetKind.ITEMS, VerbTargetKind.AIR);
	}

	/** Any aim: with no root under it a pulse only builds charge. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	@Override
	public int cadence() {
		return SynapticCurrentRules.CADENCE;
	}

	@Override
	public double bloodPerPulse() {
		return SynapticCurrentRules.ROOT_ML;
	}

	/** Priced by what this pulse will strike: read now, and struck as read. */
	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		Plan plan = plan(player);
		PRICED.put(player.getUUID(), plan);
		return SynapticCurrentRules.price(plan.root() != null, plan.links().size());
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean takesAccent() {
		return true;
	}

	@Override
	public boolean drawsOwnStream() {
		return true;
	}

	/** Long Strand reaches the root cone further (CQ-20 B). */
	@Override
	public double reachScale(Player player) {
		return HeldSkills.reach(player);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		HOLDS.put(player.getUUID(), new Hold(player.level().getGameTime()));
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		if (!(player.level() instanceof ServerLevel level)) return;
		Hold hold = HOLDS.get(player.getUUID());
		Plan plan = PRICED.remove(player.getUUID());
		if (plan == null) plan = plan(player);
		long now = level.getGameTime();
		if (hold != null) {
			ManipulationVisuals.attached(player, ManipulationVisuals.Form.LIGHTNING_CHARGE,
					SynapticCurrentRules.stormStrength(now - hold.start), SynapticCurrentRules.CADENCE + 4, 1);
		}
		LivingEntity root = plan.root();
		if (root == null || !root.isAlive()) return;
		if (hold != null) hold.lastRoot = root.getId();
		BloodManipulation owner = forms.jolt().get();
		double mastery = SkillPointHelper.getCrimsonMasteryMultiplier(player);
		double work = Math.min(1.0D, pulse.workScale());
		Discharge discharge = new Discharge();
		int links = plan.links().size();
		// The web is the pulse's whole look (SynapticCurrentGeometry): no HutosLib bolt doubles the trunk or the links.
		strike(player, level, owner, root, (float) (SynapticCurrentRules.rootDamage(links) * mastery * work), discharge, now);
		ConductionManager.energizeTouching(player, root, discharge);
		Vec3 rootChest = root.getBoundingBox().getCenter();
		// The trunk: from the caster's hand to the root, keyed to the caster. The last pulse's trunk is retired first, so each
		// pulse replays the whole web (strike, links, flare, fray) instead of refreshing a fraying one.
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.SYNAPTIC_WEB, 0.0D, 0, 0);
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.SYNAPTIC_WEB, rootChest, 0.0D, WEB_CUE_TICKS, root.getId());
		for (int i = 0; i < links; i++) {
			LivingEntity link = plan.links().get(i);
			strike(player, level, owner, link, (float) (SynapticCurrentRules.LINK_DAMAGE * mastery * work), discharge, now);
			// Each link: from the root to it, its index as the radius and its id as the count.
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.SYNAPTIC_WEB, rootChest, link.getBoundingBox().getCenter(),
					i + 1, WEB_CUE_TICKS, link.getId());
		}
		level.playSound(null, root.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.3F,
				1.9F - 0.1F * links);
	}

	/** One body struck by the pulse: a Ductilis hit (Disrupted) that leaves it live for this caster's current. */
	private static void strike(ServerPlayer player, ServerLevel level, BloodManipulation owner, LivingEntity body, float damage,
			Discharge discharge, long now) {
		if (!ConductionManager.claimHit(player, body, discharge)) return;
		if (ManipulationCombatHelper.hurt(owner, player, body, level, damage, SynapticCurrentRules.DISRUPTED_TICKS, 1)) {
			Map<Integer, Long> live = LIVE.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
			// A body no longer live reads as never struck, so it leaves the map rather than gather in it.
			live.values().removeIf(struck -> !SynapticCurrentRules.live(struck, now));
			live.put(body.getId(), now);
		}
	}

	/** The accent grounds the charge round the caster as Activation Potential, then the hold ends. */
	@Override
	public boolean accent(ServerPlayer player) {
		Hold hold = HOLDS.get(player.getUUID());
		if (hold == null) return false;
		long charge = player.level().getGameTime() - hold.start;
		if (!SynapticCurrentRules.accentTakes(charge)) return false;
		BloodManipulation potential = forms.potential().get();
		if (Moveset.knows(player, potential) && !potential.isOnCooldown(player)) {
			float chargeTicks = (float) (SynapticCurrentRules.accentStrength(charge) * potential.getRequiredChargeTicks());
			potential.tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(), chargeTicks);
		}
		finish(player);
		return true;
	}

	/** A release at full charge throws Synaptic Storm from the last root, or the aimed body; any other end is plain. */
	@Override
	public void end(ServerPlayer player, boolean released) {
		Hold hold = HOLDS.remove(player.getUUID());
		PRICED.remove(player.getUUID());
		if (hold == null) return;
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.LIGHTNING_CHARGE, 0.0D, 0, 0);
		long charge = player.level().getGameTime() - hold.start;
		if (!released || !player.isAlive() || !SynapticCurrentRules.stormTakes(charge)) return;
		if (!(forms.storm().get() instanceof SynapticStormManip storm)) return;
		if (!Moveset.knows(player, storm) || storm.isOnCooldown(player)) return;
		LivingEntity from = player.level().getEntity(hold.lastRoot) instanceof LivingEntity last && last.isAlive()
				&& ManipulationCombatHelper.canHarm(player, last) ? last : rootUnderAim(player);
		storm.castFrom(player, from, (float) (SynapticCurrentRules.stormStrength(charge) * storm.getRequiredChargeTicks()));
	}

	/** A pulse it could not pay strikes nothing: the bodies read for its price are forgotten. */
	@Override
	public void refused(ServerPlayer player) {
		PRICED.remove(player.getUUID());
	}

	/** The hold is spent by its accent: it ends here, and the release that stops the use finds nothing to throw. */
	private static void finish(ServerPlayer player) {
		HOLDS.remove(player.getUUID());
		PRICED.remove(player.getUUID());
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.LIGHTNING_CHARGE, 0.0D, 0, 0);
		SculptingSessions.end(player, false);
		player.stopUsingItem();
	}

	// ── Reading the bodies ──

	/** The root under the aim and the charged bodies it links, read now. */
	private static Plan plan(ServerPlayer player) {
		LivingEntity root = rootUnderAim(player);
		if (root == null || !(player.level() instanceof ServerLevel level)) return new Plan(null, List.of());
		long now = level.getGameTime();
		Vec3 rootChest = root.getBoundingBox().getCenter();
		Vec3 rootEye = root.getEyePosition();
		List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class,
				new AABB(rootChest, rootChest).inflate(SynapticCurrentRules.LINK_RADIUS + 1.0D),
				body -> body != root && body != player && body.isAlive() && ManipulationCombatHelper.canHarm(player, body));
		Map<Integer, LivingEntity> byId = new HashMap<>();
		List<SynapticCurrentRules.Near> read = new ArrayList<>();
		for (LivingEntity body : near) {
			byId.put(body.getId(), body);
			read.add(new SynapticCurrentRules.Near(body.getId(), body.getBoundingBox().getCenter().distanceTo(rootChest),
					charged(player, body, now), ConductionManager.visible(level, rootEye, body.getEyePosition(), player)));
		}
		List<LivingEntity> links = SynapticCurrentRules.links(read).stream().map(near1 -> byId.get(near1.id())).toList();
		return new Plan(root, links);
	}

	/** The body under the aim: nearest in the root cone that the caster may harm and can see. */
	@Nullable
	private static LivingEntity rootUnderAim(ServerPlayer player) {
		double range = SynapticCurrentRules.ROOT_RANGE * SkillPointHelper.getSanguineReachMultiplier(player) * HeldSkills.reach(player);
		Vec3 eye = player.getEyePosition();
		return ManipulationCombatHelper.cone(player, eye, player.getLookAngle(), range, SynapticCurrentRules.ROOT_DOT).stream()
				.filter(body -> body != player && body.isAlive())
				.min(Comparator.comparingDouble((LivingEntity body) -> body.getBoundingBox().getCenter().distanceToSqr(eye))
						.thenComparingInt(LivingEntity::getId))
				.orElse(null);
	}

	/** Whether {@code body} carries charge the current can run along: any level of Disrupted, or live for this caster. */
	private static boolean charged(ServerPlayer player, LivingEntity body, long now) {
		if (SchoolStates.charged(body)) return true;
		Map<Integer, Long> mine = LIVE.get(player.getUUID());
		Long struck = mine == null ? null : mine.get(body.getId());
		return struck != null && SynapticCurrentRules.live(struck, now);
	}

	// ── Queries ──

	/** Ticks of charge {@code player}'s current has built, or -1 with no hold. Server only. */
	public static long charge(Player player) {
		Hold hold = HOLDS.get(player.getUUID());
		return hold == null ? -1L : player.level().getGameTime() - hold.start;
	}

	/** Whether {@code body} is live for {@code player}'s current now. Server only; for tests. */
	public static boolean live(Player player, LivingEntity body) {
		Map<Integer, Long> mine = LIVE.get(player.getUUID());
		Long struck = mine == null ? null : mine.get(body.getId());
		return struck != null && SynapticCurrentRules.live(struck, player.level().getGameTime());
	}

	public static void clearSessionState() {
		HOLDS.clear();
		PRICED.clear();
		LIVE.clear();
	}

	public static void logout(Player player) {
		HOLDS.remove(player.getUUID());
		PRICED.remove(player.getUUID());
		LIVE.remove(player.getUUID());
	}
}

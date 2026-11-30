package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.entity.projectile.BloodNeedleEntity;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandSculpting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * The needle family's heavy in the weapon grip (blood moveset, stage 3), one loadout entry on Blood Needle: it builds the
 * school's count. It takes Blood Shot's shape: the hold charges and pays nothing through the quick-release window. Let go
 * inside it and a burst of five forged needles leaves in a tight cone, one priced pulse of Blood Needle, or, with the Fan
 * chosen as the family's variant, seven across a flat arc paid by the Fan. Held past it, needles form round the caster,
 * one a pulse up to six, plain forged needles until the Lance is unlocked and barbed piercing ones after; a full volley
 * costs nothing to hold. Letting go looses them all, and each homes on a needled body near the aim; a full Lance volley
 * pins what it strikes longer for every needle in it. The attack button looses one early.
 *
 * <p>Each volley lodges at most one needle in each body it reaches ({@link LodgedNeedles}). The holds and the homing
 * flights are session maps cleared through {@code TransientServerStateEvents}; the flights are steered by a
 * {@link MovesetTicks} ticker after the key is let go.
 */
public final class NeedleVolleySculpting implements VerbSculpting {
	/** The most needles that hover at once (the strand renderer draws this many round the caster). */
	public static final int MAX_NEEDLES = NeedleVolleyGestureRules.MAX_NEEDLES;
	/** How far apart the needles of one volley start, so six do not leave from one point. */
	public static final double SPREAD = 0.28D;
	/** How fast the caster walks with a volley hovering, as a share of their pace. */
	public static final double PACE = 0.75D;
	/** The homing ticker's name, and the longest any loosed needle is steered. */
	public static final String HOMING = "ferric.homing";
	private static final int HOMING_TICKS = 40;

	/** One caster's hold: ticks held, needles hovering, and whether short blood stopped it forming more. */
	private static final class Hold {
		int ticks;
		int hovering;
		boolean dry;
	}

	/** A loosed needle steered toward its target. */
	private record Flight(BloodNeedleEntity needle, LivingEntity target, long until) {
	}

	private static final Map<UUID, Hold> HOLDS = new HashMap<>();
	private static final Map<UUID, List<Flight>> FLIGHTS = new HashMap<>();
	private static final int CUE_TICKS = NeedleVolleyGestureRules.HOLD_CADENCE + 8;

	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.AIR);
	}

	@Override
	public boolean claims(Player player, VerbTarget target) {
		return !(target instanceof VerbTarget.Block block) || !StrandSculpting.takesBlood(player.level(), block);
	}

	/** The charge is free; each needle that forms, and each quick release, is paid as its own pulse. */
	@Override
	public double bloodPerPulse() {
		return 0.0D;
	}

	/** Every tick, so the hold counts its own ticks and a quick release always reaches {@link #end}. */
	@Override
	public int cadence() {
		return 1;
	}

	@Override
	public boolean drawsOwnStream() {
		return true;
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
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, PACE);
	}

	@Override
	public double reachScale(Player player) {
		return HeldSkills.reach(player);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		HOLDS.put(player.getUUID(), new Hold());
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
	}

	/** One held tick: past the quick-release window a needle forms each pulse, paid through the hold's owner. */
	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		Hold hold = HOLDS.get(player.getUUID());
		if (hold == null) return;
		hold.ticks++;
		if (hold.dry || !NeedleVolleyGestureRules.formsNeedle(hold.ticks, hold.hovering)) return;
		BloodManipulation owner = holdOwner(player);
		if (owner == null || PulsePrice.pay(player, owner, NeedleVolleyGestureRules.HOLD_PRICE,
				NeedleVolleyGestureRules.HOLD_CADENCE, 0).isEmpty()) {
			// Short of blood: no more needles form, and the ones that hover stay.
			hold.dry = true;
			return;
		}
		hold.hovering++;
		player.level().playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.5F, 1.3F + 0.1F * hold.hovering);
		show(player, hold.hovering, CUE_TICKS);
	}

	/** The needles round the caster: a keyed cue whose size is how many hover. */
	private static void show(ServerPlayer player, int count, int ticks) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.STRAND_ACCENT, player.position(), count, ticks,
				StrandCue.encodeAccent(StrandCue.Accent.VOLLEY, EnumBloodTemper.FERRIC, EnumBloodTemper.ANIMUS));
	}

	/** The attack button looses one needle early, with Whipcrack; it homes as the rest will. */
	@Override
	public boolean accent(ServerPlayer player) {
		Hold hold = HOLDS.get(player.getUUID());
		if (hold == null || hold.hovering <= 0 || !loose(player, 1, true, false)) return false;
		hold.hovering--;
		show(player, hold.hovering, CUE_TICKS);
		return true;
	}

	/**
	 * Letting go: inside the quick-release window the burst (or the chosen Fan), on a real release only; past it, every
	 * hovering needle loosed, a full Lance volley pinning.
	 */
	@Override
	public void end(ServerPlayer player, boolean released) {
		Hold hold = HOLDS.remove(player.getUUID());
		if (hold == null) return;
		show(player, 0, 0);
		if (!player.isAlive()) return;
		if (hold.hovering <= 0) {
			if (released && Moveset.weaponGrip(player) && NeedleVolleyGestureRules.quickRelease(hold.ticks)) {
				gesture(player, fanChosen(player));
			}
			return;
		}
		boolean full = hold.hovering >= MAX_NEEDLES && lance(player);
		loose(player, hold.hovering, false, full);
	}

	// ── The quick release ──

	/** Whether the Fan is the needle family's chosen variant. */
	private static boolean fanChosen(Player player) {
		return "blood_needle_fan".equals(Moveset.variant(player, "blood_needle"));
	}

	/** The burst or the fan, one priced pulse of its own form, on the family's gesture cooldown. */
	static boolean gesture(ServerPlayer player, boolean fan) {
		BloodManipulation owner = ManipulationInit.getByName(fan ? "blood_needle_fan" : "blood_needle");
		if (owner == null || !(player.level() instanceof ServerLevel level)) return false;
		if (!FerricCooldowns.ready(player, FerricCooldowns.BURST)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.blood_needle.burst_cooling")
					.withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		OptionalDouble work = PulsePrice.pay(player, owner, fan ? NeedleVolleyGestureRules.FAN_PRICE : NeedleVolleyGestureRules.BURST_PRICE, 1);
		if (work.isEmpty()) return false;
		FerricCooldowns.start(player, FerricCooldowns.BURST, NeedleVolleyGestureRules.GESTURE_COOLDOWN_TICKS);
		int count = fan ? NeedleVolleyGestureRules.FAN_NEEDLES : NeedleVolleyGestureRules.BURST_NEEDLES;
		double base = (fan ? NeedleVolleyGestureRules.FAN_BASE : NeedleVolleyGestureRules.BURST_BASE)
				* SkillPointHelper.getCrimsonMasteryMultiplier(player);
		float speed = fan ? NeedleVolleyGestureRules.FAN_SPEED : NeedleVolleyGestureRules.BURST_SPEED;
		RandomSource random = player.getRandom();
		LodgedNeedles.Volley volley = LodgedNeedles.volley(player, false);
		Vec3 from = NeedleFlickStrike.head(player);
		try (var cast = SchoolDamage.cast(owner, player, 1.0F, (float) work.getAsDouble())) {
			for (int i = 0; i < count; i++) {
				float yaw = fan ? NeedleVolleyGestureRules.fanYaw(i)
						: (random.nextFloat() * 2.0F - 1.0F) * NeedleVolleyGestureRules.BURST_CONE;
				float pitch = fan ? 0.0F : (random.nextFloat() * 2.0F - 1.0F) * NeedleVolleyGestureRules.BURST_CONE;
				Vec3 direction = Vec3.directionFromRotation(player.getXRot() + pitch, player.getYRot() + yaw);
				BloodNeedleEntity needle = forged(level, player, owner, base);
				needle.setPos(from);
				needle.shoot(direction.x, direction.y, direction.z, speed, 0.0F);
				LodgedNeedles.tag(needle, volley);
				level.addFreshEntity(needle);
			}
		}
		level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.6F, fan ? 1.2F : 1.5F);
		return true;
	}

	// ── The volley ──

	/** The memory the hold's needles are paid by and struck as: the Lance once it is unlocked, else Blood Needle. */
	@Nullable
	private static BloodManipulation holdOwner(Player player) {
		BloodManipulation lance = ManipulationInit.getByName("blood_needle_lance");
		if (lance != null && Moveset.knows(player, lance)) return lance;
		return ManipulationInit.getByName("blood_needle");
	}

	private static boolean lance(Player player) {
		BloodManipulation lance = ManipulationInit.getByName("blood_needle_lance");
		return lance != null && Moveset.knows(player, lance);
	}

	/**
	 * Looses {@code count} hovering needles from beside the caster's head along their look, homing on a needled body
	 * near the aim; an accent's needle takes Whipcrack, a full Lance volley pins.
	 */
	private static boolean loose(ServerPlayer player, int count, boolean accent, boolean pins) {
		BloodManipulation owner = holdOwner(player);
		if (owner == null || !(player.level() instanceof ServerLevel level)) return false;
		boolean barbed = lance(player);
		Vec3 look = player.getLookAngle();
		Vec3 side = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
		side = side.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
		Vec3 up = side.cross(look).normalize();
		float base = (float) (NeedleVolleyGestureRules.holdBase(barbed) * SkillPointHelper.getCrimsonMasteryMultiplier(player));
		double damage = accent ? HeldSkills.accentDamage(player, base) : base;
		LivingEntity target = homingTarget(player);
		LodgedNeedles.Volley volley = LodgedNeedles.volley(player, pins);
		List<BloodNeedleEntity> loosed = new ArrayList<>();
		try (var cast = SchoolDamage.cast(owner, player, 1)) {
			for (int i = 0; i < count; i++) {
				// Round a small ring beside the head, as they hovered.
				double angle = i * Math.PI * 2.0D / MAX_NEEDLES;
				Vec3 from = player.getEyePosition().add(side.scale(Math.cos(angle) * SPREAD)).add(up.scale(Math.sin(angle) * SPREAD + 0.15D));
				BloodNeedleEntity needle = forged(level, player, owner, damage);
				needle.setPos(from);
				if (barbed) needle.configurePiercing(NeedleVolleyGestureRules.LANCE_PIERCE);
				needle.shoot(look.x, look.y, look.z, NeedleVolleyGestureRules.holdSpeed(barbed), 0.25F);
				LodgedNeedles.tag(needle, volley);
				level.addFreshEntity(needle);
				loosed.add(needle);
			}
		}
		if (target != null) home(player, loosed, target);
		level.playSound(null, player.blockPosition(), SoundInit.MANIPULATION_BLOOD_NEEDLE_LANCE_VOLLEY.get(), SoundSource.PLAYERS, 0.6F, 1.0F);
		return true;
	}

	private static BloodNeedleEntity forged(ServerLevel level, ServerPlayer player, BloodManipulation owner, double base) {
		BloodNeedleEntity needle = BloodNeedleEntity.fromManipulation(level, player, player.getMainHandItem());
		needle.setBaseDamage(base);
		needle.setForged(true);
		needle.setDamageTemper(owner.getTend());
		needle.setSecondaryDamageTemper(owner.getSecondaryTend());
		return needle;
	}

	// ── Homing ──

	/** The needled body the caster may harm and sees, nearest the aim inside the homing cone and range; null with none. */
	@Nullable
	public static LivingEntity homingTarget(Player player) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		double[] aim = {look.x, look.y, look.z};
		return ManipulationCombatHelper.hostileTargets(player, player.level(), NeedleVolleyGestureRules.HOMING_RANGE).stream()
				.filter(LodgedNeedles::needled)
				.filter(body -> body.getBoundingBox().getCenter().distanceTo(eye) <= NeedleVolleyGestureRules.HOMING_RANGE)
				.filter(body -> ManipulationCombatHelper.visible(player, body))
				.filter(body -> NeedleVolleyGestureRules.degreesBetween(aim, toward(eye, body)) <= NeedleVolleyGestureRules.HOMING_CONE)
				.min(Comparator.comparingDouble(body -> NeedleVolleyGestureRules.degreesBetween(aim, toward(eye, body))))
				.orElse(null);
	}

	private static double[] toward(Vec3 from, LivingEntity body) {
		Vec3 to = body.getBoundingBox().getCenter().subtract(from);
		return new double[] {to.x, to.y, to.z};
	}

	/** Steers {@code needles} at {@code target} from the next tick, as long as each flies and the target stands. */
	private static void home(ServerPlayer player, List<BloodNeedleEntity> needles, LivingEntity target) {
		long until = player.level().getGameTime() + HOMING_TICKS;
		List<Flight> flights = FLIGHTS.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
		for (BloodNeedleEntity needle : needles) flights.add(new Flight(needle, target, until));
		if (!MovesetTicks.running(player, HOMING)) MovesetTicks.start(player, HOMING, new MovesetTicks.Ticker() {
			@Override
			public boolean tick(ServerPlayer owner) {
				return steer(owner);
			}

			@Override
			public void end(ServerPlayer owner, MovesetTicks.End why) {
				FLIGHTS.remove(owner.getUUID());
			}
		});
	}

	/** One tick of every flight: each needle turns at most the homing turn toward its target. False when none is left. */
	private static boolean steer(ServerPlayer player) {
		List<Flight> flights = FLIGHTS.get(player.getUUID());
		if (flights == null) return false;
		long now = player.level().getGameTime();
		flights.removeIf(flight -> {
			BloodNeedleEntity needle = flight.needle();
			Vec3 velocity = needle.getDeltaMovement();
			// A needle that stuck, struck or was lost stops; so does one whose target fell or left the caster's reach.
			if (needle.isRemoved() || velocity.lengthSqr() < 0.04D || now > flight.until() || !flight.target().isAlive()
					|| flight.target().level() != needle.level() || !ManipulationCombatHelper.canHarm(player, flight.target())) return true;
			Vec3 to = flight.target().getBoundingBox().getCenter().subtract(needle.position());
			double[] turned = NeedleVolleyGestureRules.turnToward(new double[] {velocity.x, velocity.y, velocity.z},
					new double[] {to.x, to.y, to.z}, NeedleVolleyGestureRules.HOMING_TURN);
			double speed = velocity.length();
			needle.setDeltaMovement(turned[0] * speed, turned[1] * speed, turned[2] * speed);
			needle.hasImpulse = true;
			needle.hurtMarked = true;
			return false;
		});
		return !flights.isEmpty();
	}

	/** Needles hovering round {@code player}, or 0 with no volley held. */
	public static int hovering(Player player) {
		Hold hold = HOLDS.get(player.getUUID());
		return hold == null ? 0 : hold.hovering;
	}

	/** Ticks {@code player}'s hold has run, or -1 with none. */
	public static int heldTicks(Player player) {
		Hold hold = HOLDS.get(player.getUUID());
		return hold == null ? -1 : hold.ticks;
	}

	/** Loosed needles {@code player} is steering now. */
	public static int homing(Player player) {
		List<Flight> flights = FLIGHTS.get(player.getUUID());
		return flights == null ? 0 : flights.size();
	}

	public static void clearSessionState() {
		HOLDS.clear();
		FLIGHTS.clear();
	}

	public static void logout(Player player) {
		HOLDS.remove(player.getUUID());
		FLIGHTS.remove(player.getUUID());
	}
}

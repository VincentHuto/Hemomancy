package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbReach;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * Glacial Grasp under held Projection: a hand of ice that closes. Held on a creature, frost rises round it as a hand
 * over a second; once formed the hand holds the creature where it stands and drives a Rime level into it each pulse.
 * The hand keeps its creature wherever the caster then looks. The attack button squeezes: the hand shatters and the
 * creature takes damage that grows with how long it was held. A boss is slowed, not held.
 *
 * <p>The family's heavy (blood moveset, stage 3, {@link GlacialGraspGestures}): inside the quick window the hold claims
 * any aim, pays nothing and acts on nothing, so a press let go at once reaches {@link #end} wherever it was aimed and
 * bursts Cryogenic Pulse through that form's own cast. A hand on a Set body is formed at once. Let go at full grip with
 * no squeeze, the Rimebound Sentence passes the hold on through its own cast. A hold opened on open air that finds no
 * creature by the end of the window lets go quietly, and the next tick claims as the hand always has: a creature only.
 *
 * <p>It claims only a creature the caster may harm, outside the window. Water still freezes under this memory's narrow
 * Sculpting, which is tried first outside the weapon grip.
 */
public final class GlacialGraspSculpting implements VerbSculpting {
	/** One caster's grip: the creature in the hand (none while it searches) and the ticks it has been there. */
	private static final class Grip {
		int target;
		int held;

		Grip(int target, int held) {
			this.target = target;
			this.held = held;
		}

		boolean searching() {
			return target < 0;
		}
	}

	private static final Map<UUID, Grip> GRIPS = new HashMap<>();
	/** Player to the game time a new hand may form after a squeeze. */
	private static final Map<UUID, Long> SPENT = new HashMap<>();
	private static final int CUE_TICKS = DEFAULT_CADENCE + 8;

	@Override
	public Set<VerbTargetKind> wants() {
		// Every kind, so a quick release reaches the pulse whatever is under the crosshair (water and dropped items too).
		return Set.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.FLUID, VerbTargetKind.ITEMS, VerbTargetKind.AIR);
	}

	/** A creature the caster may harm; inside the quick window any aim, so a quick release always reaches the pulse. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		if (target instanceof VerbTarget.Creature creature && ManipulationCombatHelper.canHarm(player, creature.living())) return true;
		return inWindow(player);
	}

	@Override
	public boolean admits(ServerPlayer player, VerbTarget target) {
		if (!(target instanceof VerbTarget.Creature)) return true;
		Long back = SPENT.get(player.getUUID());
		return back == null || player.level().getGameTime() >= back;
	}

	@Override
	public double bloodPerPulse() {
		return GlacialGraspRules.BLOOD_PER_PULSE;
	}

	/** Free while the hand searches or inside the quick window, which belongs to the pulse's own price. */
	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		Grip grip = GRIPS.get(player.getUUID());
		if (inWindow(player) || (grip != null && grip.searching()) || (grip == null && !(target instanceof VerbTarget.Creature))) {
			return 0.0D;
		}
		return GlacialGraspRules.BLOOD_PER_PULSE;
	}

	/** Inside the quick window the opening is free and works nothing, so a tap after any other pulse still opens it. */
	@Override
	public boolean opensAtOnce(ServerPlayer player) {
		return inWindow(player);
	}

	/** It draws itself: the hand pours no ordinary stream toward the aim while this holds the channel. */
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
		return HeldSkills.pace(player, GlacialGraspRules.PACE);
	}

	@Override
	public double reachScale(Player player) {
		return HeldSkills.reach(player);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		if (target instanceof VerbTarget.Creature creature && ManipulationCombatHelper.canHarm(player, creature.living())) {
			take(player, creature.living(), new Grip(-1, 0));
			return;
		}
		GRIPS.put(player.getUUID(), new Grip(-1, 0));
	}

	/** The hand closes on {@code body}: formed at once if it is Set. */
	private static void take(ServerPlayer player, LivingEntity body, Grip grip) {
		grip.target = body.getId();
		grip.held = GlacialGraspGestures.startGrip(RimeSet.set(body));
		GRIPS.put(player.getUUID(), grip);
		player.level().playSound(null, body.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.8F, 0.6F);
	}

	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		Grip grip = GRIPS.get(player.getUUID());
		if (grip == null) return;
		if (grip.searching()) {
			// A hand opened on the air takes the first creature swept into it inside the window, or lets go quietly.
			if (aimed instanceof VerbTarget.Creature creature && ManipulationCombatHelper.canHarm(player, creature.living())) {
				take(player, creature.living(), grip);
			} else if (!inWindow(player)) {
				SculptingSessions.end(player, false);
			}
			return;
		}
		LivingEntity target = gripped(player);
		if (target == null) {
			SculptingSessions.end(player, false);
			return;
		}
		grip.held++;
		if (!GlacialGraspRules.holds(grip.held) || !GlacialGraspGestures.acts(MovesetHolds.heldTicks(player))
				|| HemoEntityPredicates.isBoss(target)) return;
		// Held: it does not walk, and what pushes it does not carry it.
		Vec3 motion = target.getDeltaMovement();
		target.setDeltaMovement(0.0D, Math.min(0.0D, motion.y), 0.0D);
		if (target instanceof Mob mob) mob.getNavigation().stop();
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		Grip grip = GRIPS.get(player.getUUID());
		LivingEntity held = gripped(player);
		if (grip == null || held == null || inWindow(player)) return;
		show(player, held, CUE_TICKS);
		if (!GlacialGraspRules.holds(grip.held)) return;
		SchoolStates.apply(player, held, SchoolState.RIME, GlacialGraspRules.RIME_TICKS, 1);
		ManipulationVisuals.attached(held, ManipulationVisuals.Form.FROZEN_VEINS, held.getBbWidth(), CUE_TICKS, 1);
		boolean boss = HemoEntityPredicates.isBoss(held);
		held.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, GlacialGraspRules.HOLD_TICKS,
				boss ? GlacialGraspRules.BOSS_SLOW_AMPLIFIER : 9, false, false, true), player);
	}

	@Override
	public boolean accent(ServerPlayer player) {
		Grip grip = GRIPS.get(player.getUUID());
		LivingEntity target = gripped(player);
		if (grip == null || target == null || !(player.level() instanceof ServerLevel level)) return false;
		float squeeze = GlacialGraspRules.squeeze(grip.held);
		BloodManipulation grasp = manipulation(player);
		if (squeeze <= 0.0F || grasp == null) return false;
		float damage = HeldSkills.accentDamage(player, (float) (squeeze * SkillPointHelper.getCrimsonMasteryMultiplier(player)));
		target.invulnerableTime = 0;
		try (var cast = SchoolDamage.cast(grasp, player, 1)) {
			ManipulationCombatHelper.hurt(grasp, player, target, level, damage, HeldSkills.accentState(player, GlacialGraspRules.RIME_TICKS),
					GlacialGraspRules.SQUEEZE_RIME);
		}
		Vec3 centre = target.getBoundingBox().getCenter();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.CRUOR_BREAK, centre, centre.add(0.0D, 0.5D, 0.0D),
				Math.max(0.8D, target.getBbWidth()), 18);
		level.playSound(null, target.blockPosition(), SoundInit.MANIPULATION_GLACIAL_GRASP_SHATTER.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
		SPENT.put(player.getUUID(), level.getGameTime() + GlacialGraspRules.SPENT_TICKS);
		// A squeeze ends the hold as a hand closing, never a release: no Sentence follows it.
		SculptingSessions.end(player, false);
		return true;
	}

	@Override
	public void end(ServerPlayer player, boolean released) {
		Grip grip = GRIPS.remove(player.getUUID());
		if (grip == null) return;
		LivingEntity body = grip.searching() || !(player.level().getEntity(grip.target) instanceof LivingEntity living) ? null : living;
		if (body != null) show(player, body, 0);
		if (!released || !player.isAlive()) return;
		switch (GlacialGraspGestures.release(MovesetHolds.heldTicks(player), body == null ? 0 : grip.held, false)) {
			case PULSE -> {
				if (ManipulationInit.getByName(GlacialGraspGestures.PULSE_OWNER) instanceof CryogenicPulseManip pulse) pulse.gesture(player);
			}
			case SENTENCE -> {
				if (body != null && ManipulationInit.getByName(GlacialGraspGestures.SENTENCE_OWNER) instanceof RimeboundSentenceManip sentence) {
					sentence.gesture(player, body);
				}
			}
			case OPEN -> {
			}
		}
	}

	/** Whether {@code player}'s heavy hold is still inside the quick window, on either side. */
	private static boolean inWindow(Player player) {
		return GlacialGraspGestures.inWindow(MovesetHolds.heldTicks(player));
	}

	/** The hand round {@code target}: a keyed cue on the creature, refreshed each pulse and retired with a zero life. */
	private static void show(ServerPlayer player, LivingEntity target, int ticks) {
		ManipulationVisuals.attached(target, ManipulationVisuals.Form.STRAND_ACCENT, player.position(),
				Math.max(0.5D, target.getBbWidth()), ticks, StrandCue.encodeAccent(StrandCue.Accent.GRASP, EnumBloodTemper.CONGEATIO, null));
	}

	/**
	 * The creature in {@code player}'s hand, or null while the hand searches or once its creature is dead, gone, no
	 * longer theirs to harm, or carried past the hand's leash.
	 */
	@Nullable
	public static LivingEntity gripped(Player player) {
		Grip grip = GRIPS.get(player.getUUID());
		if (grip == null || grip.searching() || !(player.level().getEntity(grip.target) instanceof LivingEntity target)
				|| !target.isAlive()) return null;
		if (!ManipulationCombatHelper.canHarm(player, target)) return null;
		double leash = VerbReach.of(player, Verb.PROJECT) * HeldSkills.reach(player) * GlacialGraspRules.LEASH + target.getBbWidth();
		return player.getEyePosition().distanceTo(target.getBoundingBox().getCenter()) <= leash ? target : null;
	}

	/** Ticks {@code player}'s hand has been on its creature, or 0 with none. */
	public static int held(Player player) {
		Grip grip = GRIPS.get(player.getUUID());
		return grip == null || grip.searching() ? 0 : grip.held;
	}

	private static BloodManipulation manipulation(Player player) {
		SculptingSessions.Session session = SculptingSessions.current(player);
		return session == null ? null : ManipulationInit.getByName(session.manipulation());
	}

	public static void clearSessionState() {
		GRIPS.clear();
		SPENT.clear();
	}

	public static void logout(Player player) {
		GRIPS.remove(player.getUUID());
		SPENT.remove(player.getUUID());
	}
}

package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbReach;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandSculpting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * Hematic Flare under held Projection: a searchlight, the Flare family's hold. A beam of light runs from the hand along
 * the look to the first block in its way, and goes wherever the caster turns. Every body it passes over that the caster
 * may harm is Illuminated, which strips concealment, and stays outlined for a few seconds after the beam has moved on.
 * Held on one body the beam heats Lux's focus ({@link LuxFocus}), the one body the glint and the pane warm as well; the
 * attack button spends the heat as a flash that wounds and blinds the focus. The beam itself does not wound.
 *
 * <p>Blood moveset, stage 3: held to full heat, the beam on the focus for the last {@link FlareBeamRules#VERDICT_FOCUS_TICKS}
 * ticks, and let go, it looses the White Verdict down its line, paid through the Verdict as one pulse at its own price,
 * when the Verdict is known (a form of the Flare at level 4) and off its cooldown. Anything short keeps the heat.
 */
public final class FlareBeamSculpting implements VerbSculpting {
	/** One caster's beam: when it last marked each body, its last flash, how long it has held, and its run on the focus. */
	private static final class Beam {
		long lastFlash = Long.MIN_VALUE / 2;
		int heldTicks;
		int onFocus;
		/** Ticks until the beam's hum loop is played again; the first waits out the ignition. */
		int humIn = FlareBeamRules.HUM_START_TICKS;
		final Map<Integer, Long> marked = new HashMap<>();
	}

	private static final Map<UUID, Beam> BEAMS = new HashMap<>();
	private static final int CUE_TICKS = DEFAULT_CADENCE + 8;

	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.AIR);
	}

	@Override
	public boolean claims(Player player, VerbTarget target) {
		return !(target instanceof VerbTarget.Block block) || !StrandSculpting.takesBlood(player.level(), block);
	}

	@Override
	public double bloodPerPulse() {
		return FlareBeamRules.BLOOD_PER_PULSE;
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
		return HeldSkills.pace(player, FlareBeamRules.PACE);
	}

	@Override
	public double reachScale(Player player) {
		return HeldSkills.reach(player);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		BEAMS.put(player.getUUID(), new Beam());
		player.level().playSound(null, player.blockPosition(), SoundInit.MANIPULATION_HEMATIC_FLARE_BEAM_START.get(), SoundSource.PLAYERS, 0.4F, 1.0F);
	}

	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		Beam beam = BEAMS.get(player.getUUID());
		if (beam == null) return;
		beam.heldTicks++;
		if (--beam.humIn <= 0) {
			player.level().playSound(null, player.blockPosition(), SoundInit.MANIPULATION_HEMATIC_FLARE_BEAM_LOOP.get(), SoundSource.PLAYERS, 0.4F, 1.0F);
			beam.humIn = FlareBeamRules.HUM_LOOP_TICKS;
		}
		long now = player.level().getGameTime();
		List<LivingEntity> lit = lit(player);
		for (LivingEntity body : lit) {
			Long last = beam.marked.get(body.getId());
			if (last != null && now - last < FlareBeamRules.MARK_LOCKOUT) continue;
			beam.marked.put(body.getId(), now);
			SchoolStates.apply(player, body, SchoolState.ILLUMINATED, FlareBeamRules.ILLUMINATED_TICKS, 1);
			body.addEffect(new MobEffectInstance(MobEffects.GLOWING, FlareBeamRules.OUTLINE_TICKS, 0, false, false, false), player);
		}
		// The focus is heated by the beam on the body it rests on: the focus itself while it is in the beam, else the
		// nearest body, which takes the focus only once the old one has gone cold.
		LivingEntity focus = LuxFocus.focus(player);
		LivingEntity on = focus != null && lit.contains(focus) ? focus
				: lit.stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
		boolean landed = on != null && LuxFocus.feed(player, on, LuxFocusRules.Feed.BEAM);
		beam.onFocus = landed ? beam.onFocus + 1 : 0;
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		Beam beam = BEAMS.get(player.getUUID());
		if (beam != null) show(player, beam, CUE_TICKS);
	}

	/**
	 * The beam: a keyed cue on the caster. Its size is the beam's reach; the focus's heat rides in the cue's far point's
	 * x, and its y is 1 while the beam is primed (the release would loose the Verdict).
	 */
	private static void show(ServerPlayer player, Beam beam, int ticks) {
		double heat = LuxFocus.heat(player);
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.STRAND_ACCENT,
				new Vec3(heat, FlareBeamRules.primed(beam.onFocus, heat) ? 1.0D : 0.0D, 0.0D), reach(player), ticks,
				StrandCue.encodeAccent(StrandCue.Accent.BEAM, EnumBloodTemper.LUX, EnumBloodTemper.FLAMMEUS));
	}

	@Override
	public boolean accent(ServerPlayer player) {
		Beam beam = BEAMS.get(player.getUUID());
		BloodManipulation flare = manipulation(player);
		if (beam == null || flare == null || !(player.level() instanceof ServerLevel level)) return false;
		long now = level.getGameTime();
		double heat = LuxFocus.heat(player);
		if (now - beam.lastFlash < FlareBeamRules.FLASH_COOLDOWN || !FlareBeamRules.mayFlash(heat)) return false;
		LivingEntity target = LuxFocus.focus(player);
		if (target == null || !target.isAlive() || !lit(player).contains(target)) return false;
		float damage = HeldSkills.accentDamage(player,
				(float) (FlareBeamRules.flash(heat) * SkillPointHelper.getCrimsonMasteryMultiplier(player)));
		target.invulnerableTime = 0;
		try (var cast = SchoolDamage.cast(flare, player, 1)) {
			ManipulationCombatHelper.hurt(flare, player, target, level, damage,
					HeldSkills.accentState(player, FlareBeamRules.FLASH_ILLUMINATED_TICKS), 1);
		}
		target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, FlareBeamRules.BLIND_TICKS, 0, false, true, true), player);
		Vec3 at = target.getBoundingBox().getCenter();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.STRAND_ACCENT, at, at.add(player.getLookAngle()), 1.0D + heat, 14,
				StrandCue.encodeAccent(StrandCue.Accent.PIERCE, EnumBloodTemper.LUX, EnumBloodTemper.FLAMMEUS));
		level.playSound(null, target.blockPosition(), SoundInit.MANIPULATION_HEMATIC_FLARE_PIERCE.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
		LuxFocus.spend(player);
		beam.lastFlash = now;
		beam.onFocus = 0;
		show(player, beam, CUE_TICKS);
		return true;
	}

	/**
	 * The beam goes out. Let go after a full-heat hold on the focus, it looses the White Verdict down its line (paid
	 * through the Verdict); otherwise, a quick release included, it only closes, and the heat stays for a flash.
	 */
	@Override
	public void end(ServerPlayer player, boolean released) {
		Beam beam = BEAMS.remove(player.getUUID());
		if (beam == null) return;
		show(player, beam, 0);
		if (released) judge(player, beam);
	}

	/** The release's one rule ({@link FlareBeamRules#loosesVerdict}); paid, the Verdict leaves the Staff's head. */
	private static void judge(ServerPlayer player, Beam beam) {
		BloodManipulation verdict = ManipulationInit.getByName(WhiteVerdictManip.ID);
		LivingEntity focus = LuxFocus.focus(player);
		int held = MovesetHolds.heldTicks(player) >= 0 ? Math.max(beam.heldTicks, MovesetHolds.heldTicks(player)) : beam.heldTicks;
		boolean ready = verdict != null && Moveset.knows(player, verdict) && !verdict.isOnCooldown(player);
		if (!FlareBeamRules.loosesVerdict(held, MovesetTuning.quickRelease(beam.heldTicks), beam.onFocus, LuxFocus.heat(player),
				focus != null && lit(player).contains(focus), ready)) return;
		OptionalDouble paid = PulsePrice.pay(player, verdict, FlareBeamRules.VERDICT_PRICE, FlareBeamRules.VERDICT_CADENCE, 1);
		// Blood short: the beam simply ends, and the heat is kept.
		if (paid.isEmpty()) return;
		Vec3 look = player.getLookAngle();
		WhiteVerdictManip.loose(player, verdict, FlareBeamRules.VERDICT_CHARGE * (float) Math.min(1.0D, paid.getAsDouble()),
				player.getEyePosition(), look);
		verdict.restartCooldown(player);
		LuxFocus.spend(player);
	}

	public static double reach(Player player) {
		return VerbReach.of(player, Verb.PROJECT) * FlareBeamRules.REACH_SCALE * HeldSkills.reach(player);
	}

	/** Where the beam ends: the first block in the look's way, or its full reach. */
	public static Vec3 end(Player player) {
		Vec3 eye = player.getEyePosition();
		Vec3 far = eye.add(player.getLookAngle().scale(reach(player)));
		return player.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
	}

	/** Every body the caster may harm that the beam crosses now. */
	public static List<LivingEntity> lit(Player player) {
		return ManipulationCombatHelper.swept(player, List.<Vec3[]>of(new Vec3[] {player.getEyePosition(), end(player)}), FlareBeamRules.RADIUS);
	}

	/** The heat on {@code player}'s focus, 0 to 1 ({@link LuxFocus#heat}). */
	public static double heat(Player player) {
		return LuxFocus.heat(player);
	}

	/** Ticks the beam has rested on the focus without a break; 0 with no beam. For tests. */
	public static int ticksOnFocus(Player player) {
		Beam beam = BEAMS.get(player.getUUID());
		return beam == null ? 0 : beam.onFocus;
	}

	@Nullable
	private static BloodManipulation manipulation(Player player) {
		SculptingSessions.Session session = SculptingSessions.current(player);
		return session == null ? null : ManipulationInit.getByName(session.manipulation());
	}

	public static void clearSessionState() {
		BEAMS.clear();
	}

	public static void logout(Player player) {
		BEAMS.remove(player.getUUID());
	}
}

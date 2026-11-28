package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis;
import com.vincenthuto.hemomancy.common.manipulation.moveset.LightStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.UUID;

/**
 * The reaping cut, Mortem's school light (blood moveset, stage 3), on Hemorrhage's kit: a left click in the weapon grip
 * with any Mortem family active draws a short crescent across the look from the Staff's head ({@link ReapingCutRules}).
 * The first two bodies along the swing take a small direct Mortem hit; its worth is what it leaves: Blood Loss a little
 * longer each cut on a blood-bearing body, Necrosis kept on, and on the third cut on one body inside the reap window,
 * Wither. Each body's invulnerability is reset first, so the next cut and Blood Loss's own ticks never swallow it.
 *
 * <p>A cut that finds a body is paid through Hemorrhage as one pulse ({@link PulsePrice}); a swing at nothing costs
 * nothing. Every click is taken while Hemorrhage is known, so a mashed click never falls through to the plain whip: one
 * inside the recovery does nothing, one that cannot be paid swings and lands nothing. A dry cut (Temper short) lands
 * softer and adds less Blood Loss.
 *
 * <p>Each caster's last swing and each body's run of cuts are session maps, cleared through
 * {@code TransientServerStateEvents}; a run whose reap window has closed is pruned at the caster's next cut.
 */
public final class ReapingCutStrike implements LightStrike {
	/** A caster's last swing: when, which in its string, and when the string's first swing fell. */
	private record Swing(long tick, int count, long first) {
	}

	/** One body's run of cuts from one caster: when its first cut fell and how many since. */
	private record Cuts(long first, int count) {
	}

	private static final Map<UUID, Swing> SWINGS = new HashMap<>();
	private static final Map<UUID, Map<Integer, Cuts>> CUTS = new HashMap<>();

	@Override
	public boolean wants(Player player) {
		return !player.isUsingItem();
	}

	@Override
	public boolean strike(ServerPlayer player) {
		BloodManipulation owner = owner();
		if (owner == null || !Moveset.knows(player, owner)) return false;
		if (!player.isAlive() || Paralysis.blocksActions(player) || !(player.level() instanceof ServerLevel level)) return true;
		long now = level.getGameTime();
		Swing last = SWINGS.get(player.getUUID());
		if (last != null && !ReapingCutRules.recovered(now - last.tick())) return true;
		int count = ReapingCutRules.nextCut(last == null ? 0 : last.count(), last == null ? Long.MAX_VALUE : now - last.first());
		SWINGS.put(player.getUUID(), new Swing(now, count, count == 1 || last == null ? now : last.first()));
		int side = ReapingCutRules.side(count);
		List<LivingEntity> bodies = bodies(player, side);
		if (bodies.isEmpty()) {
			cue(player, count, side, end(player, side), true);
			return true;
		}
		OptionalDouble work = PulsePrice.pay(player, owner, ReapingCutRules.PRICE, ReapingCutRules.CADENCE,
				ReapingCutRules.CREDITED_USES);
		// Short of blood: the swing plays and lands nothing; the pulse has already said why.
		if (work.isEmpty()) {
			cue(player, count, side, end(player, side), true);
			return true;
		}
		boolean dry = work.getAsDouble() < 1.0D - 1.0E-6D;
		int shown = count;
		for (LivingEntity body : bodies) shown = Math.max(shown, land(player, level, owner, body, dry, now));
		cue(player, shown, side, bodies.get(0).getBoundingBox().getCenter(), false);
		return true;
	}

	/** One cut on {@code body}: the hit, then the afflictions whether or not the hit landed. Returns which cut it was. */
	private static int land(ServerPlayer player, ServerLevel level, BloodManipulation owner, LivingEntity body, boolean dry,
			long now) {
		body.invulnerableTime = 0;
		try (var cast = SchoolDamage.cast(owner, player, 1.0F)) {
			ManipulationCombatHelper.hurt(owner, player, body, level,
					ReapingCutRules.damage(SkillPointHelper.getCrimsonMasteryMultiplier(player), dry),
					ReapingCutRules.NECROSIS_TICKS, 1);
		}
		Map<Integer, Cuts> mine = CUTS.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
		// A run whose reap window has closed reads as none, so it leaves the map rather than gather in it.
		mine.values().removeIf(cuts -> ReapingCutRules.lapsed(now - cuts.first()));
		Cuts had = mine.get(body.getId());
		int cut = ReapingCutRules.nextCut(had == null ? 0 : had.count(), had == null ? Long.MAX_VALUE : now - had.first());
		if (ReapingCutRules.reaps(cut)) mine.remove(body.getId());
		else mine.put(body.getId(), new Cuts(cut == 1 || had == null ? now : had.first(), cut));
		if (!body.isAlive()) return cut;
		if (!HemoEntityPredicates.NOBLOOD.test(body)) {
			MobEffectInstance loss = body.getEffect(EffectInit.blood_loss);
			body.addEffect(new MobEffectInstance(EffectInit.blood_loss,
					ReapingCutRules.bloodLoss(loss == null ? 0 : loss.getDuration(), dry),
					loss == null ? 0 : loss.getAmplifier(), false, true), player);
		}
		SchoolStates.apply(player, body, SchoolState.NECROSIS, ReapingCutRules.NECROSIS_TICKS);
		if (ReapingCutRules.reaps(cut)) body.addEffect(new MobEffectInstance(MobEffects.WITHER, ReapingCutRules.WITHER_TICKS, 0,
				false, true), player);
		return cut;
	}

	/** The first two bodies along the swing's crescent, in the order the edge reaches them. */
	static List<LivingEntity> bodies(Player player, int side) {
		Vec3 head = head(player);
		Vec3 look = player.getLookAngle();
		Vec3 right = right(look);
		List<Vec3[]> segments = new ArrayList<>();
		double[][] path = ReapingCutRules.crescent(side);
		Vec3 previous = null;
		for (double[] point : path) {
			Vec3 at = head.add(right.scale(point[0])).add(look.scale(point[1]));
			if (previous != null) segments.add(new Vec3[] { previous, at });
			previous = at;
		}
		// The stroke's line down the middle, so a body close in front is cut too.
		segments.add(new Vec3[] { head, head.add(look.scale(ReapingCutRules.REACH)) });
		return ManipulationCombatHelper.swept(player, segments, ReapingCutRules.RADIUS).stream()
				.filter(LivingEntity::isAlive)
				.sorted(Comparator.comparingDouble(body -> ReapingCutRules.alongSwing(
						body.getBoundingBox().getCenter().subtract(head).dot(right), side)))
				.limit(ReapingCutRules.MAX_BODIES).toList();
	}

	/** Where the swing ends: the near end of the crescent on the far side. */
	private static Vec3 end(Player player, int side) {
		double[][] path = ReapingCutRules.crescent(side);
		double[] last = path[path.length - 1];
		Vec3 look = player.getLookAngle();
		return head(player).add(right(look).scale(last[0])).add(look.scale(last[1]));
	}

	/** The Staff's head, at the main hand. */
	static Vec3 head(Player player) {
		return StrandCue.hand(player.getEyePosition(), player.getLookAngle(), player.getYRot(), false);
	}

	private static Vec3 right(Vec3 look) {
		Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
		return right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
	}

	/**
	 * The cut's cue on the caster, a replay so each cut draws from the start: {@code to} the first body cut (or where the
	 * swing ends), radius 1 for a swing from the right, 2 from the left, count the cut on that body (3 the reap, with the
	 * withering seam), plus 8 for a swing that cut nothing.
	 */
	private static void cue(ServerPlayer player, int cut, int side, Vec3 to, boolean missed) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.REAPING_CUT, 0.0D, 0, 0);
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.REAPING_CUT, to, side > 0 ? 1.0D : 2.0D,
				ReapingCutRules.FRAY_END, cut + (missed ? 8 : 0));
	}

	private static BloodManipulation owner() {
		return ManipulationInit.getByName("hemorrhage");
	}

	// ── Queries ──

	/** Which cut in a string {@code player} last swung, 0 with none. For tests and the looks. */
	public static int lastSwing(Player player) {
		Swing swing = SWINGS.get(player.getUUID());
		return swing == null ? 0 : swing.count();
	}

	// ── Session state ──

	public static void clearSessionState() {
		SWINGS.clear();
		CUTS.clear();
	}

	public static void logout(Player player) {
		SWINGS.remove(player.getUUID());
		CUTS.remove(player.getUUID());
	}
}

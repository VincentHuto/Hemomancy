package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import net.minecraft.world.phys.Vec3;

/**
 * Lux blood woken (ground blood, stage 3): its numbers and the pure maths of its three reactions. Slight turns the pool to
 * light: a Lux trace is laid on its anchor cell for real light, and whatever enemy stands in it is Illuminated once a gap;
 * middle sweeps a prism of light over every enemy in reach, Illuminating and wounding each and stripping invisibility as
 * the Reveal does; major raises a faceted eye over the pool that Illuminates every enemy in reach at once and, while it
 * stands, catches hostile shots that come near it and answers each with a beam at its shooter. The catch is the Specular
 * Pane's search ({@link SpecularPaneRules}) round a point instead of a held kite.
 */
public final class LuxWakingRules {
	private LuxWakingRules() {
	}

	/** Slight: how long the pool lies as light, how often it lights what stands in it, and how long that lasts. */
	public static final int LIGHT_TICKS = 100;
	public static final int LIGHT_GAP = 20;
	public static final int TOUCH_ILLUMINATED = 120;

	/** Middle: what the sweep deals each body it lights, and how long it lights them. */
	public static final float SWEEP_DAMAGE = 3.0F;
	public static final int SWEEP_ILLUMINATED = 120;

	/** Major: how long the eye stands, how high over the pool's surface it hangs, and how long it lights what it sees. */
	public static final int EYE_TICKS = 120;
	public static final double EYE_LIFT = 1.6D, CEILING_LIFT = 1.1D;
	public static final int EYE_ILLUMINATED = 120;
	/** A shot whose path this tick comes within this many blocks of the eye is caught. */
	public static final double CATCH_REACH = SympathyRules.REACH;
	/** The farthest shooter a beam answers, in blocks. */
	public static final double ANSWER_REACH = 24.0D;
	/** What a beam lays on the shooter it answers. */
	public static final int ANSWER_ILLUMINATED = 240;

	/** The most eyes one spiller keeps open at once; past it the oldest closes. */
	public static final int MOST_EYES = 8;

	/** How long each look lasts on a client. */
	public static final int TURN_LOOK_TICKS = 20, TOUCH_LOOK_TICKS = 14, SWEEP_LOOK_TICKS = 22, ANSWER_LOOK_TICKS = 14;

	/** What each beam deals its shooter, from a pool of {@code ml}: the whole of the major reaction's damage. */
	public static float answerDamage(float ml) {
		return SympathyRules.majorDamage(ml);
	}

	/** How many shots the eye from a pool of {@code ml} answers before it closes. */
	public static int answers(float ml) {
		return SympathyRules.majorTargets(ml);
	}

	/**
	 * How far round the eye to look for shots that may come within {@link #CATCH_REACH} this tick: the reach, the fastest
	 * shot the pane's early catch searches for ({@link SpecularPaneRules#MAX_SEARCH_SPEED}) and its slack.
	 */
	public static double searchReach() {
		return CATCH_REACH + SpecularPaneRules.MAX_SEARCH_SPEED + SpecularPaneRules.SEARCH_SLACK;
	}

	/**
	 * Whether a shot at {@code from} moving {@code motion} this tick comes within {@link #CATCH_REACH} of the eye at
	 * {@code eye}: the nearest point of this tick's path to it.
	 */
	public static boolean catches(Vec3 eye, Vec3 from, Vec3 motion) {
		Vec3 to = from.add(motion);
		Vec3 line = to.subtract(from);
		double t = line.lengthSqr() < 1.0E-12D ? 0.0D : Math.max(0.0D, Math.min(1.0D, eye.subtract(from).dot(line) / line.lengthSqr()));
		return eye.distanceToSqr(from.add(line.scale(t))) <= CATCH_REACH * CATCH_REACH;
	}

	/** How far out from its surface the eye hangs, by the pool's facing (its 3D data value): lower under a ceiling. */
	public static double lift(int facing) {
		return facing == 0 ? CEILING_LIFT : EYE_LIFT;
	}

	// ── The looks' cues ──

	/** The turn's count, by the pool's facing (its 3D data value): 1 to 6. */
	public static int facingCue(int facing) {
		return 1 + Math.floorMod(facing, 6);
	}

	/** The facing (its 3D data value) a turn's count carries. */
	public static int facingOf(int count) {
		return Math.floorMod(count - 1, 6);
	}

	/** {@code WOKEN_LENS}'s count for a body lit where it stands in the pool. */
	public static final int TOUCH_CUE = 7;

	public static boolean touchCue(int count) {
		return count == TOUCH_CUE;
	}

	/** {@code PRISM_SWEEP}'s count for a ray reaching body {@code index} (the prism itself is the facing cue). */
	public static int rayCue(int index) {
		return 8 + Math.max(0, index);
	}

	public static boolean rayCueOf(int count) {
		return count >= 8;
	}

	public static int rayIndex(int count) {
		return Math.max(0, count - 8);
	}

	/** {@code EYE_ANSWER}'s count: 1 for a beam at its shooter, 2 for a shot burnt away with no line to answer along. */
	public static final int ANSWERED = 1, BURNT = 2;
}

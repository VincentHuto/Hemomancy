package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * Pure numbers for how Mortem's moveset is drawn and posed (blood moveset, stage 3): the parts of each look's timeline
 * the mechanics' rules do not already name, and where the Dead Pledge's guarding forearm lies, shared by the pose that
 * raises it and the geometry that knots it so the two agree. Each move's own phase constants stay in its rules class
 * ({@link ReapingCutRules}, {@link HungerDrawRules}, {@link DeadPledgeRules}, {@link GravewalkRules}). Free of Minecraft
 * types so the JVM tests read it.
 */
public final class MortemMovesetVisualRules {
	// ── The reaping cut ──

	/** How far the crescent's middle controls are pushed out, so the drawn arc reaches the cut's full reach. */
	public static final double CRESCENT_BOW = 1.25D;
	/**
	 * How far the drawn crescent falls per block it crosses sideways: the stroke starts high on its own side and ends low
	 * on the other, a reaper's diagonal, so the arc reads as a curve from any side and not as a flat line seen edge-on.
	 */
	public static final double CRESCENT_TILT = 0.55D;
	/** The share of the drawn arc nearest its leading point that is the edge (the business end). */
	public static final double EDGE_SHARE = 0.38D;
	/**
	 * In first person the crescent roots this far ahead of the eye and this far below it, not on the drawn Staff's head:
	 * the swing pose carries that head across the screen, and the crescent would ride it out of view.
	 */
	public static final double CUT_FIRST_PERSON_AHEAD = 0.3D, CUT_FIRST_PERSON_DROP = 0.3D;
	/** In first person the crescent is drawn this share as deep, so it crosses in front of the body it cuts, not behind it. */
	public static final double CUT_FIRST_PERSON_DEPTH = 0.5D;

	// ── The Hunger ──

	/** The bite: its thread strikes out to here, then draws back home by {@link HungerDrawRules#BITE_TICKS}. */
	public static final int BITE_OUT = 3;
	/** Where along the tether its threads braid into one strand: the last third, toward the Staff's head. */
	public static final double BRAID_AT = 0.66D;
	/** A tether drawn with no affliction on its body still shows one root. */
	public static final int MIN_ROOTS = 1;

	// ── The Dead Pledge ──

	/** The guarding arm's pose: raised forward of the shoulder and swung in across the chest, in radians. */
	public static final float GUARD_ARM_PITCH = -1.42F, GUARD_ARM_IN = 0.62F;
	/** The Staff arm's pose under the guard: dropped low and a little back, in radians. */
	public static final float STAFF_ARM_PITCH = 0.32F, STAFF_ARM_OUT = 0.14F;
	/** A shoulder's height over the feet standing and crouched, its reach to the side, and an arm's length (blocks). */
	public static final double SHOULDER = 1.375D, SHOULDER_CROUCHED = 1.12D, SHOULDER_SIDE = 0.3125D, ARM = 0.72D;
	/** Where the sternum sits over the feet and ahead of the chest. */
	public static final double STERNUM = 1.12D, STERNUM_AHEAD = 0.2D;
	/** How far the forearm's veins and knots stand off its middle toward the viewer, so the arm's model does not hide them. */
	public static final double FOREARM_STANDOFF = 0.16D;
	/** The most knots drawn on the forearm, the cap's worth. */
	public static final int MAX_KNOTS = 6;

	// ── Gravewalk ──

	/** The body hides from this tick of the sink. */
	public static final int HIDE_FROM = 3;
	/** How far the ridge runs ahead of the hidden walker, and how far it trails behind. */
	public static final double RIDGE_LEAD = 0.6D, RIDGE_TAIL = 0.45D;
	/** The rise's fray ends here (ticks after the rise), and its fingers' least and most. */
	public static final int RISE_FRAY_END = 20, RISE_FINGERS = 5, RISE_FINGERS_MAX = 9;
	/** A clot or finger tip nearer the viewer's eye than this is not drawn: at the risen walker's own eye it walls off the view. */
	public static final double RISE_EYE_CLEAR = 0.9D;

	private MortemMovesetVisualRules() {
	}

	/** The bite's thread out and back: 0 at the head, 1 at the body, home again by its end. */
	public static double bite(double age) {
		if (age <= BITE_OUT) return HemoEasing.easeInOutCubic(Math.clamp(age / BITE_OUT, 0.0D, 1.0D));
		return 1.0D - HemoEasing.smoothstep((age - BITE_OUT) / (double) (HungerDrawRules.BITE_TICKS - BITE_OUT));
	}

	/** How many roots a tether shows for {@code afflictions} on its body. */
	public static int roots(int afflictions) {
		return Math.clamp(afflictions, MIN_ROOTS, MortemAfflictions.MAX);
	}

	/** The wrench drawn taut (0 to 1) over its first ticks. */
	public static double taut(double age) {
		return HemoEasing.smoothstep(age / HungerDrawRules.WRENCH_TAUT);
	}

	/** The roots torn out (0 to 1) from the taut to the tear's end. */
	public static double tear(double age) {
		return HemoEasing.easeInOutCubic(Math.clamp((age - HungerDrawRules.WRENCH_TAUT)
				/ (double) (HungerDrawRules.WRENCH_TEAR - HungerDrawRules.WRENCH_TAUT), 0.0D, 1.0D));
	}

	/** The wrench's fray (0 present to 1 gone) after the tear. */
	public static double wrenchFray(double age) {
		return HemoEasing.smoothstep((age - HungerDrawRules.WRENCH_TEAR) / (double) (HungerDrawRules.WRENCH_FRAY - HungerDrawRules.WRENCH_TEAR));
	}

	/** The guard raised (0 to 1) over the pledge's raise. */
	public static double raised(double age) {
		return HemoEasing.smoothstep(age / DeadPledgeRules.RAISE_TICKS);
	}

	/** The hold's heartbeat at {@code time} ticks, 0 to 1: a short hard beat and a long rest. */
	public static double heartbeat(double time) {
		return Math.pow(Math.max(0.0D, Math.sin(time * 0.6D)), 4.0D);
	}

	/** Knots drawn for {@code knots}, never more than the forearm holds. */
	public static int knotsDrawn(int knots) {
		return Math.clamp(knots, 0, MAX_KNOTS);
	}

	/**
	 * The guarding forearm in the body's own frame, as {@code {sideways, up, forward}} offsets from the feet for the
	 * elbow then the wrist ({@code sideways} positive toward the guarding arm's side). The arm hangs from its shoulder,
	 * pitched forward by {@link #GUARD_ARM_PITCH} and swung in by {@link #GUARD_ARM_IN}, so the forearm lies across the
	 * chest where the pose holds it.
	 */
	public static double[][] forearm(boolean crouching) {
		double shoulder = crouching ? SHOULDER_CROUCHED : SHOULDER;
		double pitch = -GUARD_ARM_PITCH;
		// Down the arm, pitched forward: forward by sin, down by cos; then swung in toward the body's middle.
		double ahead = Math.sin(pitch), down = Math.cos(pitch);
		double forward = ahead * Math.cos(GUARD_ARM_IN), inward = ahead * Math.sin(GUARD_ARM_IN);
		double[] elbow = { SHOULDER_SIDE - inward * ARM * 0.5D, shoulder - down * ARM * 0.5D, forward * ARM * 0.5D };
		double[] wrist = { SHOULDER_SIDE - inward * ARM, shoulder - down * ARM, forward * ARM };
		return new double[][] { elbow, wrist };
	}

	/** The rise's fingers for {@code lain} ticks lain under: more the longer the walker lay still. */
	public static int riseFingers(int lain) {
		return Math.min(RISE_FINGERS_MAX, RISE_FINGERS + Math.max(0, lain) / 7);
	}

	/** Whether a walker's body is hidden {@code sinceSink} ticks into the sink. */
	public static boolean hidden(double sinceSink) {
		return sinceSink >= HIDE_FROM;
	}
}

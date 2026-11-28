package com.vincenthuto.hemomancy.common.manipulation.flammeus;

/**
 * Pure rules for the Updraft's looks (blood moveset, stage 3), read by {@code UpdraftLaunchGeometry} and the third-person
 * pose: the launch cue's scorch, jet, trail and fray; the hang's stiff column and its shudder on each pulse; the
 * plunge's comet tail; the slam's splash, tongues and fray. The cue counts are {@link UpdraftMoveRules#launchCue},
 * {@link UpdraftMoveRules#hangCue} and {@link UpdraftMoveRules#slamCue}. Every number is a first value.
 */
public final class UpdraftVisualRules {
	// ── The launch ──

	/** The scorch spreads under the take-off over these ticks. */
	public static final int SCORCH_END = 4;
	/** Expulsive's throw: its tongues run out along the ground over these ticks, as far as the throw reaches. */
	public static final int THROW_END = 8;
	public static final int THROW_TONGUES = 7;
	/** How long the jet's column is under the soles, standing, for each form (Scalding, Soaring, Expulsive). */
	private static final double[] JET_LENGTH = { 1.7D, 2.3D, 1.0D };
	/** How far the trail reaches back down toward the take-off, for each form. */
	private static final double[] TRAIL_LENGTH = { 1.6D, 2.8D, 0.7D };

	// ── The hang and the plunge ──

	/** The hang's column: its length and half-width at no stoke, and what each stoke adds. */
	public static final double HANG_LENGTH = 0.9D, HANG_LENGTH_PER_STOKE = 0.22D;
	public static final double HANG_WIDTH = 0.32D, HANG_WIDTH_PER_STOKE = 0.08D;
	/** Each hang pulse makes the column shudder for this many ticks. */
	public static final int SHUDDER_TICKS = 3;
	/** The plunge's comet tail: its length at rest and what each block a tick of falling adds. */
	public static final double TAIL_LENGTH = 1.1D, TAIL_PER_SPEED = 1.6D;

	// ── The slam ──

	public static final int SLAM_SPLASH_END = 3, SLAM_TONGUES_END = 10, SLAM_FRAY_END = UpdraftMoveRules.SLAM_CUE_TICKS;

	private UpdraftVisualRules() {
	}

	/** The form a launch cue's count names (1 + its ordinal); Scalding for anything else. */
	public static UpdraftMoveRules.Form launchForm(int count) {
		UpdraftMoveRules.Form[] forms = UpdraftMoveRules.Form.values();
		int index = count - 1;
		return index >= 0 && index < forms.length ? forms[index] : UpdraftMoveRules.Form.SCALDING;
	}

	/** Whether a hang cue's count says the body is plunging. */
	public static boolean plunging(int count) {
		return count > 8;
	}

	/** The stoke a hang cue's count carries, 0 to 3. */
	public static int hangStoke(int count) {
		int stoke = plunging(count) ? count - 9 : count - 1;
		return Math.max(0, Math.min(UpdraftMoveRules.MAX_STOKE, stoke));
	}

	/** The stoke a slam cue's count carries, 0 to 3. */
	public static int slamStoke(int count) {
		return Math.max(0, Math.min(UpdraftMoveRules.MAX_STOKE, count - 1));
	}

	public static double jetLength(UpdraftMoveRules.Form form) {
		return JET_LENGTH[form.ordinal()];
	}

	public static double trailLength(UpdraftMoveRules.Form form) {
		return TRAIL_LENGTH[form.ordinal()];
	}

	/** How much of the jet still burns {@code age} ticks into the launch: whole through the jet, gone over three ticks after. */
	public static double burning(double age, UpdraftMoveRules.Form form) {
		if (age <= form.jetTicks) return 1.0D;
		return Math.max(0.0D, 1.0D - (age - form.jetTicks) / 3.0D);
	}

	/** How much of the trail is left {@code age} ticks into the launch: whole to the jet's end plus the trail, then fraying. */
	public static double trailing(double age, UpdraftMoveRules.Form form) {
		double end = form.jetTicks + UpdraftMoveRules.TRAIL_TICKS;
		if (age <= end) return 1.0D;
		return Math.max(0.0D, 1.0D - (age - end) / UpdraftMoveRules.FRAY_TICKS);
	}

	/** How far the scorch has spread, 0 to 1. */
	public static double scorched(double age) {
		return Math.max(0.0D, Math.min(1.0D, age / SCORCH_END));
	}

	/** How far Expulsive's throw has run out along the ground, 0 to 1. */
	public static double thrown(double age) {
		return Math.max(0.0D, Math.min(1.0D, age / THROW_END));
	}

	/** How hard the hang's column shudders {@code age} ticks into the hang: a kick at each pulse, easing out. */
	public static double shudder(double age) {
		double since = age % UpdraftMoveRules.HANG_PULSE_EVERY;
		return since < SHUDDER_TICKS ? 1.0D - since / SHUDDER_TICKS : 0.0D;
	}

	public static double hangLength(int stoke) {
		return HANG_LENGTH + HANG_LENGTH_PER_STOKE * stoke;
	}

	public static double hangWidth(int stoke) {
		return HANG_WIDTH + HANG_WIDTH_PER_STOKE * stoke;
	}

	/** The comet tail's length for a body falling {@code speed} blocks a tick. */
	public static double tailLength(double speed) {
		return TAIL_LENGTH + TAIL_PER_SPEED * Math.max(0.0D, Math.min(UpdraftMoveRules.PLUNGE_SPEED, speed));
	}

	/** How far the slam's clots have been thrown out, 0 to 1. */
	public static double slamSpread(double age) {
		return Math.max(0.0D, Math.min(1.0D, age / SLAM_SPLASH_END));
	}

	/** How tall the slam's tongues stand: up through the tongues, down through the fray. */
	public static double slamStanding(double age) {
		if (age <= SLAM_SPLASH_END) return 0.0D;
		if (age <= SLAM_TONGUES_END) return Math.sin((age - SLAM_SPLASH_END) / (SLAM_TONGUES_END - SLAM_SPLASH_END) * Math.PI / 2);
		return Math.max(0.0D, 1.0D - (age - SLAM_TONGUES_END) / (double) (SLAM_FRAY_END - SLAM_TONGUES_END));
	}

	/** How far the slam has darkened to clot, 0 to 1. */
	public static double slamFray(double age) {
		return Math.max(0.0D, Math.min(1.0D, (age - SLAM_TONGUES_END) / (double) (SLAM_FRAY_END - SLAM_TONGUES_END)));
	}

	/** How many tongues stand at the slam's edge: more for a deeper stoke. */
	public static int slamTongues(int stoke) {
		return 6 + 2 * Math.max(0, Math.min(UpdraftMoveRules.MAX_STOKE, stoke));
	}
}

package com.vincenthuto.hemomancy.common.manipulation.flammeus;

/**
 * Pure rules for Cautery's looks (blood moveset, stage 3): the guarding forearm's timeline and where it is held, read the
 * same way by the third-person pose and by {@code CauteryGuardGeometry}, so the crust is drawn on the arm the model
 * raises; and the vent's throw, splash, tongues and fray. Heat travels on the cue's count ({@link CauteryRules#heatOf}).
 * No Minecraft types: points are {x, y, z} offsets from the wearer's feet, x and z along the world axes.
 */
public final class CauteryVisualRules {
	// ── The raised guard ──

	/** The crust closes over the forearm in these ticks from the raise. */
	public static final int RAISE_END = 3;
	/** How far out along the incoming blow a drunk shot's spatter is drawn in from. */
	public static final double DRINK_REACH = 1.5D;
	/** The drink: the struck point's spatter is drawn into the palm over these ticks. */
	public static final int DRINK_END = CauteryRules.DRINK_CUE_TICKS;

	// ── The vent ──

	/** After the slug lands: the splash spreads, the tongues stand, then everything frays to clot. */
	public static final int SPLASH_TICKS = 3, TONGUES_TICKS = 8;
	public static final int FRAY_END = CauteryRules.VENT_CUE_TICKS;
	public static final int MIN_TONGUES = 4, MAX_TONGUES = 8;
	/** The smoke of heat lost (a vent cue with no reach) rises for its whole life. */
	public static final int LOST_TICKS = CauteryRules.LOST_CUE_TICKS;

	// ── The guarding arm (off hand: the Staff stays in the main hand) ──

	/** How far the forearm swings up from hanging, in radians, looking level, and how much of the look's pitch it follows. */
	public static final double ARM_RAISE = 1.45D, ARM_FOLLOW = 0.5D;
	public static final double ARM_MIN = 0.6D, ARM_MAX = 2.4D;
	/** The shoulder's height standing and crouching, its offset to the side, and the palm's distance from it. */
	public static final double SHOULDER = 1.376D, SHOULDER_CROUCHING = 1.12D, SHOULDER_SIDE = 0.3125D, PALM = 0.58D;
	/** Where along the arm the elbow sits; the crust covers the arm from there to the wrist. */
	public static final double ELBOW = 0.45D, WRIST = 0.88D;

	private CauteryVisualRules() {
	}

	/** The share of a full bank the heat is, 0 to 1. */
	public static double heatShare(int heat) {
		return Math.max(0, Math.min(CauteryRules.HEAT_CAP, heat)) / CauteryRules.HEAT_CAP;
	}

	/** How far the crust has closed {@code age} ticks after the raise, 0 to 1. */
	public static double raised(double age) {
		return Math.max(0.0D, Math.min(1.0D, age / RAISE_END));
	}

	/** How many flame tongues stand out of a vent's splash at {@code heat}: four at the least, eight at a full bank. */
	public static int tongues(int heat) {
		return MIN_TONGUES + (int) Math.round((MAX_TONGUES - MIN_TONGUES) * heatShare(heat));
	}

	/**
	 * The forearm's swing up from hanging for a look {@code pitchDegrees} (the entity's: positive looks down), so the palm
	 * is held toward where the vent will go. The pose's {@code xRot} is this, negated.
	 */
	public static double armAngle(double pitchDegrees) {
		double angle = ARM_RAISE - ARM_FOLLOW * Math.toRadians(pitchDegrees);
		return Math.max(ARM_MIN, Math.min(ARM_MAX, angle));
	}

	/** The guarding shoulder, from the feet: {@code side} is +1 for the wearer's right arm, -1 for the left. */
	public static double[] shoulder(double bodyYawDegrees, boolean crouching, double scale, int side) {
		double yaw = Math.toRadians(bodyYawDegrees);
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double height = (crouching ? SHOULDER_CROUCHING : SHOULDER) * scale;
		return new double[] { rx * side * SHOULDER_SIDE * scale, height, rz * side * SHOULDER_SIDE * scale };
	}

	/** A point {@code along} the raised arm (0 the shoulder, 1 the palm), from the feet. */
	public static double[] alongArm(double bodyYawDegrees, double pitchDegrees, boolean crouching, double scale, int side,
			double raise, double along) {
		double[] shoulder = shoulder(bodyYawDegrees, crouching, scale, side);
		double yaw = Math.toRadians(bodyYawDegrees);
		double fx = -Math.sin(yaw), fz = Math.cos(yaw);
		double angle = armAngle(pitchDegrees) * Math.max(0.0D, Math.min(1.0D, raise));
		double reach = PALM * scale * along;
		double down = Math.cos(angle) * reach, forward = Math.sin(angle) * reach;
		return new double[] { shoulder[0] + fx * forward, shoulder[1] - down, shoulder[2] + fz * forward };
	}

	/** Ticks the vent's slug flies before it splashes {@code distance} away, as the server times it. */
	public static int flight(double distance) {
		return CauteryRules.slugTicks(distance);
	}

	/** How far the slug has flown {@code age} ticks into a vent whose flight is {@code flight} ticks, 0 to 1. */
	public static double thrown(double age, int flight) {
		double t = Math.max(0.0D, Math.min(1.0D, age / Math.max(1, flight)));
		// It leaves the palm fast and arrives fast: a thrown weight, barely eased.
		return t * (0.85D + 0.15D * t);
	}

	/** How far the splash has spread {@code landed} ticks after the slug arrived, 0 to 1. */
	public static double splashed(double landed) {
		return Math.max(0.0D, Math.min(1.0D, landed / SPLASH_TICKS));
	}

	/** How tall the tongues stand {@code landed} ticks after the slug arrived: up through the tongues, down through the fray. */
	public static double standing(double landed, int flight) {
		double rise = (landed - SPLASH_TICKS) / (double) TONGUES_TICKS;
		if (rise <= 0) return 0.0D;
		if (rise < 1) return Math.sin(rise * Math.PI / 2);
		double fray = (landed - SPLASH_TICKS - TONGUES_TICKS) / (double) Math.max(1, FRAY_END - flight - SPLASH_TICKS - TONGUES_TICKS);
		return Math.max(0.0D, 1.0D - fray);
	}

	/** How far the splash has darkened to clot by {@code landed} ticks after it arrived, 0 to 1. */
	public static double fray(double landed, int flight) {
		double start = SPLASH_TICKS + TONGUES_TICKS;
		double span = Math.max(1, FRAY_END - flight - start);
		return Math.max(0.0D, Math.min(1.0D, (landed - start) / span));
	}
}

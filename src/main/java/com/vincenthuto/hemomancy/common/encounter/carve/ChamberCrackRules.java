package com.vincenthuto.hemomancy.common.encounter.carve;

/**
 * Where the crack a Mind Spike tears in a Chamber's sky sits, and whether a look is aimed at it. The crack is fixed in
 * the room's frame: low above the horizon, straight beyond the Arbor as seen walking in from the gate (the gate is at
 * +z, so the crack is toward -z). Angles are Minecraft's: yaw 180 faces -z, a negative pitch looks up.
 *
 * <p>The crack is a long gash, not a point, and the Arbor stands in front of its middle: a look counts as aimed
 * anywhere along the gash's length, within {@link #ACROSS_DEGREES} above or below it.
 */
public final class ChamberCrackRules {
	/** Facing -z: beyond the Arbor as seen from the gate. */
	public static final float YAW = 180.0F;
	/** Thirty degrees above the horizon. */
	public static final float PITCH = -30.0F;
	/** The gash leans a little off level; {@code ChamberSkyCrack} draws it with the same lean. */
	public static final float ROLL_DEGREES = -9.0F;
	/** Half the gash's length as the eye sees it ({@code ChamberSkyCrack} draws 100 long at 100 away). */
	public static final float HALF_SPAN_DEGREES = 26.5F;
	/** How far above or below the gash a look may stray and still count as aimed at it. */
	public static final float ACROSS_DEGREES = 12.0F;

	/** The crack's frame: toward its centre, along the gash, across it. */
	private static final double[] CENTRE = direction(YAW, PITCH);
	private static final double[] ALONG;
	private static final double[] ACROSS;

	static {
		// Right of the look (forward x world up), then the look's own up (right x forward), then the lean.
		double rx = -CENTRE[2], rz = CENTRE[0];
		double length = Math.max(1.0E-9D, Math.sqrt(rx * rx + rz * rz));
		rx /= length;
		rz /= length;
		double ux = -rz * CENTRE[1], uy = rz * CENTRE[0] - rx * CENTRE[2], uz = rx * CENTRE[1];
		double roll = Math.toRadians(ROLL_DEGREES);
		double cos = Math.cos(roll), sin = Math.sin(roll);
		ALONG = new double[] {rx * cos + ux * sin, uy * sin, rz * cos + uz * sin};
		ACROSS = new double[] {-rx * sin + ux * cos, uy * cos, -rz * sin + uz * cos};
	}

	private ChamberCrackRules() {
	}

	/** Whether a look of this yaw and pitch falls on the gash: along its length, within {@link #ACROSS_DEGREES} of it. */
	public static boolean aimed(float yaw, float pitch) {
		double[] look = direction(yaw, pitch);
		double forward = dot(look, CENTRE);
		if (forward <= 0.0D) return false;
		double along = Math.toDegrees(Math.atan2(dot(look, ALONG), forward));
		double across = Math.toDegrees(Math.atan2(dot(look, ACROSS), forward));
		return Math.abs(along) <= HALF_SPAN_DEGREES && Math.abs(across) <= ACROSS_DEGREES;
	}

	/** The unit look vector of a yaw and pitch, as {@code Entity.calculateViewVector} builds it: {x, y, z}. */
	public static double[] direction(float yaw, float pitch) {
		double yawRad = Math.toRadians(yaw);
		double pitchRad = Math.toRadians(pitch);
		double horizontal = Math.cos(pitchRad);
		return new double[] {-Math.sin(yawRad) * horizontal, -Math.sin(pitchRad), Math.cos(yawRad) * horizontal};
	}

	private static double dot(double[] a, double[] b) {
		return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
	}
}

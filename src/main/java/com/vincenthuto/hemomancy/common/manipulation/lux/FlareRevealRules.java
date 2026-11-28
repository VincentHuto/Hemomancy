package com.vincenthuto.hemomancy.common.manipulation.lux;

/**
 * The Reveal, Hematic Flare's R cast (blood moveset, stage 3), as plain numbers: a piercing, harmless line that lights
 * every body it passes and strips its invisibility, ahead of a Verdict. The glint is the Flare's quick hit now; the
 * Reveal does what nothing else in the school does along a whole line.
 */
public final class FlareRevealRules {
	/** The line's reach before Sanguine Reach and Bright Eyed, and how far either side of it a body is caught. */
	public static final double RANGE = 24.0D, RADIUS = 0.6D;
	/** How long a revealed body stays Illuminated, before Bright Eyed's lengthening. */
	public static final int ILLUMINATED_TICKS = 180;
	/** How long the line's cue lives. */
	public static final int CUE_TICKS = 18;

	private FlareRevealRules() {
	}

	/** The line's reach for the caster's Sanguine Reach multiplier and Bright Eyed perception multiplier. */
	public static double range(double reachMultiplier, double perceptionMultiplier) {
		return RANGE * Math.max(0.0D, reachMultiplier) * Math.max(0.0D, perceptionMultiplier);
	}

	/** Whether a body's invisibility is stripped: every body the line lights but a boss. */
	public static boolean strips(boolean boss) {
		return !boss;
	}
}

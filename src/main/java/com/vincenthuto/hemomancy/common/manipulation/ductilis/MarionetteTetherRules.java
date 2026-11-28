package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * The Command's puppet strings as plain numbers (blood moveset, stage 3: Sanguine Marionette's hold, drawn by
 * {@code MarionetteTetherGeometry}). A puppeteer's control, never a leash: a short crackling cross-bar floats over the
 * caster's hand, tilting with the aim, and four fine strings run from its two ends to the puppet's shoulders and knees.
 * Nothing is anchored at the nape (that is Hematic Impressment's sigil). The strings emerge from the bar (0 to 4), sway
 * and sag while held, snap taut on each order (a pale pulse runs down the strings that move the limbs, the others
 * slacken, 0 to 6) and part from the bar first as the hold is let go. Times are ticks. No Minecraft types, so it can be
 * tested on the JVM.
 */
public final class MarionetteTetherRules {
	/** The four strings: the puppet's left and right shoulders, then its left and right knees. */
	public static final int LEFT_SHOULDER = 0, RIGHT_SHOULDER = 1, LEFT_KNEE = 2, RIGHT_KNEE = 3, STRINGS = 4;
	/** The phases, in ticks: the strings emerge, an order snaps, the sprig at an ordered face flares then withers. */
	public static final int EMERGE_TICKS = 4, SNAP_TICKS = 6, SPRIG_FLARE_TICKS = 2;
	/** Where the strings meet the puppet, as shares of its height (up) and of its width (out from the middle). */
	public static final double SHOULDER_HEIGHT = 0.78D, SHOULDER_OUT = 0.5D, KNEE_HEIGHT = 0.28D, KNEE_OUT = 0.24D;
	/** The bar: how far above the hand it floats, its half length, and how much it tips with the aim's pitch. */
	public static final double BAR_RISE = 0.34D, BAR_HALF = 0.26D, BAR_TIP = 0.45D;
	/** A string's slack sag at its middle, as a share of its length, and the share of it a taut string keeps. */
	public static final double SAG = 0.07D, TAUT_SAG = 0.15D;
	/** The ordered face's sprig and the withered stub it leaves while the order stands. */
	public static final float SPRIG_REST = 0.22F;

	private MarionetteTetherRules() {
	}

	/** How far the strings have emerged from the bar toward the puppet, 0 to 1. */
	public static double emerge(double age) {
		return HemoEasing.clamp01(age / EMERGE_TICKS);
	}

	/** Whether {@code string} is drawn from the bar's right end (else its left). */
	public static boolean rightEnd(int string) {
		return string == RIGHT_SHOULDER || string == RIGHT_KNEE;
	}

	/** Whether {@code string} runs to a shoulder (else a knee). */
	public static boolean shoulder(int string) {
		return string == LEFT_SHOULDER || string == RIGHT_SHOULDER;
	}

	/**
	 * Whether an order snaps {@code string} taut. A walk to a face moves the legs: both knee strings. A strike at an
	 * enemy moves the arm on the enemy's side and the opposite leg: that shoulder string and the other knee's.
	 * {@code side} is where the order lies across the puppet, positive to its right.
	 */
	public static boolean taut(int string, boolean enemy, double side) {
		if (!enemy) return !shoulder(string);
		boolean right = side >= 0.0D;
		if (shoulder(string)) return rightEnd(string) == right;
		return rightEnd(string) != right;
	}

	/** The snap's strength {@code since} ticks after an order, 1 at the order falling to 0 by {@link #SNAP_TICKS}. */
	public static double snap(double since) {
		if (since < 0.0D || since >= SNAP_TICKS) return 0.0D;
		double t = since / SNAP_TICKS;
		return (1.0D - t) * (1.0D - t);
	}

	/** Where the pale pulse is along a taut string {@code since} ticks after an order: bar 0, joint 1; -1 when gone. */
	public static double pulse(double since) {
		if (since < 0.0D || since >= SNAP_TICKS) return -1.0D;
		return since / SNAP_TICKS;
	}

	/** A string's sag at its middle, as a share of its length: slack, less as it snaps taut, more as an untaut one slackens. */
	public static double sag(boolean taut, double snap) {
		return taut ? SAG * (1.0D - (1.0D - TAUT_SAG) * snap) : SAG * (1.0D + 0.6D * snap);
	}

	/** The ordered face's sprig {@code since} ticks after the order: flaring to 1, then withering to its rest. */
	public static float sprig(double since) {
		if (since < 0.0D) return 0.0F;
		if (since < SPRIG_FLARE_TICKS) return (float) (since / SPRIG_FLARE_TICKS);
		if (since >= SNAP_TICKS) return SPRIG_REST;
		double t = (since - SPRIG_FLARE_TICKS) / (SNAP_TICKS - SPRIG_FLARE_TICKS);
		return (float) (1.0D - (1.0D - SPRIG_REST) * t);
	}

	/**
	 * Where a string comes apart as the hold lets go, {@code fray} 0 to 1: the end at the bar first (its share of the way
	 * down the string from the bar), so the strings fall away from the hand onto the puppet.
	 */
	public static double partedFromBar(double fray) {
		return HemoEasing.clamp01(fray * 1.6D);
	}
}

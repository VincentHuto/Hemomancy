package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * Pure numbers for the reaping cut, Mortem's school light (blood moveset, stage 3; {@link ReapingCutStrike}): a short
 * aimed cut whose worth is what it leaves. Each cut lays Blood Loss a little longer and keeps Necrosis on the body; the
 * third cut on one body inside the reap window also lays Wither. Free of Minecraft types so the JVM tests read it.
 */
public final class ReapingCutRules {
	/** Blood one cut costs, through Hemorrhage, as one pulse. */
	public static final double PRICE = 10.0D;
	/** Ticks between cuts: the recovery, and the cadence the Temper band is read at (25 mL/s, the 1-a-second band). */
	public static final int CADENCE = 8;
	/** Ordinary uses one landed cut credits to Hemorrhage. */
	public static final int CREDITED_USES = 1;
	/** How far the cut reaches from the Staff's head. */
	public static final double REACH = 3.5D;
	/** The whole arc across the look, in degrees. */
	public static final double ARC_DEGREES = 70.0D;
	/** How far in front of the head the arc's near ends run. */
	public static final double NEAR = 1.5D;
	/** How far either side of a swept segment a body's box still counts as cut. */
	public static final double RADIUS = 0.6D;
	/** Most bodies one cut lands on, the first along the swing. */
	public static final int MAX_BODIES = 2;
	/** The cut's direct Mortem hit, before Crimson Mastery. */
	public static final float DAMAGE = 1.0F;
	/** A dry cut (Temper short) lands at this share. */
	public static final float DRY_SCALE = 0.7F;
	/** Blood Loss each cut adds to a blood-bearing body, and a dry cut's. */
	public static final int BLOOD_LOSS_TICKS = 40, DRY_BLOOD_LOSS_TICKS = 25;
	/** Blood Loss never stacks past this. */
	public static final int BLOOD_LOSS_CAP = 200;
	/** Necrosis each cut keeps on the body, at least. */
	public static final int NECROSIS_TICKS = 120;
	/** The third cut inside this many ticks of the first reaps. */
	public static final int REAP_WINDOW = 30;
	/** The cut on which a string reaps. */
	public static final int REAP_CUT = 3;
	/** Wither the reap lays (level I). */
	public static final int WITHER_TICKS = 60;

	/** The cue's timeline, in ticks: draw, cut, hang, fray. */
	public static final int DRAW_END = 1, CUT_END = 4, HANG_END = 7, FRAY_END = 12;

	private ReapingCutRules() {
	}

	/** Whether a cut may land {@code sinceLast} ticks after the last one (none yet: {@link Long#MAX_VALUE}). */
	public static boolean recovered(long sinceLast) {
		return sinceLast >= CADENCE;
	}

	/** Blood Loss after a cut: {@code current} ticks plus the cut's, never past the cap. */
	public static int bloodLoss(int current, boolean dry) {
		int added = dry ? DRY_BLOOD_LOSS_TICKS : BLOOD_LOSS_TICKS;
		return Math.min(BLOOD_LOSS_CAP, Math.max(0, current) + added);
	}

	/** The cut's damage at {@code mastery}, softer when it ran dry. */
	public static float damage(double mastery, boolean dry) {
		return (float) (DAMAGE * Math.max(0.0D, mastery) * (dry ? DRY_SCALE : 1.0D));
	}

	/**
	 * Which cut this is on one body: the next after {@code previous} when the string's first cut fell inside the reap
	 * window ({@code sinceFirst} ticks ago), else 1 again. After a reap the count starts over.
	 */
	public static int nextCut(int previous, long sinceFirst) {
		if (previous <= 0 || previous >= REAP_CUT || sinceFirst > REAP_WINDOW) return 1;
		return previous + 1;
	}

	/** Whether this cut reaps. */
	/** Whether a run of cuts whose first fell {@code sinceFirst} ticks ago has closed: its next cut starts a new run. */
	public static boolean lapsed(long sinceFirst) {
		return sinceFirst > REAP_WINDOW;
	}

	public static boolean reaps(int cut) {
		return cut >= REAP_CUT;
	}

	/** Which side the swing starts from: the first cut of a string from the right, then alternating. */
	public static int side(int cut) {
		return cut % 2 == 1 ? 1 : -1;
	}

	/**
	 * The swing's path in the look's own frame, as {@code {sideways, forward}} pairs from the Staff's head: a crescent
	 * from the near end on {@code side} across the far arc to the near end on the other side, then the stroke's line
	 * down the middle, so a body close in front is cut too. Consecutive points are the swept segments.
	 */
	public static double[][] crescent(int side) {
		double half = Math.toRadians(ARC_DEGREES / 2.0D);
		double inner = Math.toRadians(ARC_DEGREES / 6.0D);
		double s = side >= 0 ? 1.0D : -1.0D;
		return new double[][] {
				{ s * NEAR * Math.sin(half), NEAR * Math.cos(half) },
				{ s * REACH * Math.sin(inner), REACH * Math.cos(inner) },
				{ -s * REACH * Math.sin(inner), REACH * Math.cos(inner) },
				{ -s * NEAR * Math.sin(half), NEAR * Math.cos(half) } };
	}

	/** Where along the swing a point at {@code sideways} lies, 0 at its start to 1 at its end: the cut's order. */
	public static double alongSwing(double sideways, int side) {
		double half = REACH * Math.sin(Math.toRadians(ARC_DEGREES / 2.0D));
		double s = side >= 0 ? 1.0D : -1.0D;
		return Math.clamp((half - s * sideways) / (2.0D * half), 0.0D, 1.0D);
	}

	/** The cut's edge drawn across, 0 to 1, from the draw to the end of the cut. */
	public static double cut(double age) {
		return HemoEasing.easeInOutCubic(Math.clamp((age - DRAW_END) / (double) (CUT_END - DRAW_END), 0.0D, 1.0D));
	}

	/** The cut's fade, 0 present to 1 gone, over the fray. */
	public static double fray(double age) {
		return Math.clamp((age - HANG_END) / (double) (FRAY_END - HANG_END), 0.0D, 1.0D);
	}
}

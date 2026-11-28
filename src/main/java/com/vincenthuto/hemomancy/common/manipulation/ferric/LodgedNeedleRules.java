package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * Lodged needles (blood moveset, stage 3), as plain numbers: the count of forged needles a body carries beside its
 * Lodestone, what builds it and what each handle is worth. Lodestone's levels stay 1; the count is its own field. Free
 * of Minecraft types, so it can be tested on the JVM.
 *
 * <p>Built a needle at a time: the flick, the first needle of each volley to reach a body, a Retort barb. Spent by the
 * pillar's pin (all), the run's forks (one a fork), the accent's throw (all), Recoil's shove (one) and the Collapse (all).
 */
public final class LodgedNeedleRules {
	/** How many needles a body holds for anyone (SS-1 extended to the count). */
	public static final int BASE_CAP = 3;
	/** How many it holds for a caster in a full Edacious set. */
	public static final int RAISED_CAP = 5;
	/** How long the needles stay: they fall out together when Lodestone ends, this long after the last refresh. */
	public static final int LODESTONE_TICKS = 160;

	/** The pillar's pull on a body, before its own share, and what each needle adds to the Lodestone multiplier. */
	public static final double PILLAR_PULL = 0.22D;
	public static final double PILLAR_LODESTONE = 1.5D, PILLAR_PER_NEEDLE = 0.15D;
	/** A needled body drawn this close to the pillar is pinned: its motion cut to this share, for so long a needle. */
	public static final double PIN_RADIUS = 1.3D, PIN_MOTION = 0.1D;
	public static final int PIN_TICKS_PER_NEEDLE = 10;

	/** The run's accent throws a needled body up this far, and this much more a needle. */
	public static final double THROW_BASE = 0.4D, THROW_PER_NEEDLE = 0.1D;

	/** Lodestone Collapse catches a needled body this much further out a needle, to at most this much. */
	public static final double COLLAPSE_REACH_PER_NEEDLE = 1.0D, COLLAPSE_REACH_MAX = 5.0D;

	/** A full Lance volley's pin: Slowness for this long, this much longer a needle in the struck body, at most this. */
	public static final int LANCE_PIN_BASE = ForgedNeedleRules.LANCE_PIN_TICKS;
	public static final int LANCE_PIN_PER_NEEDLE = 5, LANCE_PIN_MAX = 45;

	/** The shafts in a body: they sink in over this long when the count rises, and rip out over this long when spent. */
	public static final int ARRIVE_TICKS = 3, SPENT_TICKS = 6;
	/** Lodged shafts are drawn within this many blocks. */
	public static final double DRAW_RANGE = 32.0D;
	/** Where a shaft sits on the body: within the upper share of its height. */
	public static final double SHAFT_BAND = 2.0D / 3.0D;

	private LodgedNeedleRules() {
	}

	/** The count a caster builds to: three, or five in a full Edacious set. */
	public static int cap(boolean raised) {
		return raised ? RAISED_CAP : BASE_CAP;
	}

	/**
	 * The count after one forged needle reaches a body: one more, up to {@code cap}, unless this volley already lodged
	 * one in it (only the first needle of a volley to reach a body lodges). A count already above the cap is never
	 * lowered.
	 */
	public static int lodge(int current, int cap, boolean volleyAlreadyLodged) {
		int held = Math.max(0, current);
		if (volleyAlreadyLodged || held >= cap) return held;
		return Math.min(cap, held + 1);
	}

	/** The count after a hit that is not a forged needle (a blade, an axe, a bite): unchanged. */
	public static int otherHit(int current) {
		return Math.max(0, current);
	}

	/** The count after {@code spent} needles are spent, never below 0. */
	public static int spend(int current, int spent) {
		return Math.max(0, Math.max(0, current) - Math.max(0, spent));
	}

	/** Whether a body with {@code needles} is needled. */
	public static boolean needled(int needles) {
		return needles >= 1;
	}

	/**
	 * The pillar's pull multiplier on a body: 1 bare, 1.5 on bare Lodestone, then 1.5 + 0.15 a needle (2.25 at five).
	 */
	public static double pillarMultiplier(boolean lodestone, int needles) {
		if (!lodestone && needles <= 0) return 1.0D;
		return PILLAR_LODESTONE + PILLAR_PER_NEEDLE * Math.max(0, needles);
	}

	/** The pillar's pull on a body this tick: {@link #PILLAR_PULL} by {@link #pillarMultiplier}. */
	public static double pillarPull(boolean lodestone, int needles) {
		return PILLAR_PULL * pillarMultiplier(lodestone, needles);
	}

	/** How long a needled body is pinned against the pillar: ten ticks a needle. */
	public static int pinTicks(int needles) {
		return PIN_TICKS_PER_NEEDLE * Math.max(0, needles);
	}

	/** How high the run's accent throws a needled body, before its knockback resistance. */
	public static double throwSpeed(int needles) {
		return THROW_BASE + THROW_PER_NEEDLE * Math.max(0, needles);
	}

	/** How much further than the charge's radius Lodestone Collapse catches a body with {@code needles}. */
	public static double collapseReach(int needles) {
		return Math.min(COLLAPSE_REACH_MAX, COLLAPSE_REACH_PER_NEEDLE * Math.max(0, needles));
	}

	/** A full Lance volley's pin on a body that carries {@code needles}: 20 ticks and 5 a needle, at most 45. */
	public static int lancePinTicks(int needles) {
		return Math.min(LANCE_PIN_MAX, LANCE_PIN_BASE + LANCE_PIN_PER_NEEDLE * Math.max(0, needles));
	}

	/** Each lodged shaft's sinking in, 0 to 1 past full with an overshoot, {@code age} ticks after the count rose. */
	public static double arrive(double age) {
		if (age >= ARRIVE_TICKS) return 1.0D;
		double t = HemoEasing.clamp01(age / ARRIVE_TICKS);
		return t + Math.sin(t * Math.PI) * 0.2D;
	}

	/** A spent shaft ripping out, 0 seated to 1 gone, {@code age} ticks after the spend. */
	public static double spent(double age) {
		return HemoEasing.smoothstep(HemoEasing.clamp01(age / SPENT_TICKS));
	}

	/**
	 * A shaft's seat on the body, seeded by the body's entity id and the needle's slot: {height share from the feet,
	 * angle round the body in radians, tilt in radians}. No arrival direction is synced, so this is what places it.
	 */
	public static double[] seat(int entityId, int slot) {
		long seed = (entityId * 0x9E3779B97F4A7C15L) ^ (slot * 0xBF58476D1CE4E5B9L);
		double a = ((seed >>> 11) & 0xFFFF) / 65535.0D;
		double b = ((seed >>> 27) & 0xFFFF) / 65535.0D;
		double c = ((seed >>> 43) & 0xFFFF) / 65535.0D;
		return new double[] {1.0D - SHAFT_BAND + SHAFT_BAND * a, a * 0.5D + b * Math.PI * 2.0D, (c - 0.5D) * 0.9D};
	}
}

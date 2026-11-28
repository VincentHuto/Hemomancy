package com.vincenthuto.hemomancy.common.manipulation.congeatio;

/**
 * Congeatio's light in the weapon grip, the rime string (blood moveset, stage 3), as plain numbers. Each tap throws the
 * next beat of a three-beat string: a flurry of rime shards that bursts a few paces ahead into a splash of frost, and on
 * the third beat a fan of three. The taps are paced by the Rime build limit, so every beat whose splash takes the same
 * body builds on it, and one string Sets a knot of bodies close in front. Past about six blocks it reaches nothing: a
 * body at range is the drawn javelin's.
 */
public final class RimeStringRules {
	/** The beats in a string; the last is the fan. */
	public static final int BEATS = 3;
	/** A tap closer than this to the last beat is dropped, never queued: the Rime build limit. */
	public static final int MIN_GAP_TICKS = 10;
	/** A tap later than this after the last beat starts the string again. */
	public static final int MAX_GAP_TICKS = 18;
	/** A flurry's speed in blocks a tick, and the ticks it flies before it bursts on its own. */
	public static final double FLURRY_SPEED = 1.4D;
	public static final int FLURRY_LIFE_TICKS = 4;
	/** A flurry's half-width at launch and at its burst: it widens to catch a body just off the line close in. */
	public static final double BOX_AT_LAUNCH = 0.3D, BOX_AT_BURST = 0.75D;
	/** The splash round a beat's burst, and round each of the fan's three. */
	public static final double SPLASH_RADIUS = 1.75D, FAN_SPLASH_RADIUS = 1.0D;
	/** The fan's spread either side of the look, in the horizontal plane. */
	public static final double FAN_SPREAD_DEGREES = 25.0D;
	/** What a splash deals each body in it, before Crimson Mastery, and the Rime it lays (one more on a wet body). */
	public static final float SPLASH_DAMAGE = 1.0F;
	public static final int SPLASH_RIME = 1, WET_RIME_BONUS = 1;
	/** How long a splash's Rime lasts. */
	public static final int RIME_TICKS = 120;
	/** Water sources within this many blocks of a burst freeze, at most {@link #FREEZE_CAP} cells, for a while. */
	public static final int FREEZE_RADIUS = 1, FREEZE_CAP = 9, FREEZE_TICKS = 60;
	/** Blood a beat costs before the ledger; the fan costs twice. */
	public static final double BEAT_ML = 4.0D, FAN_ML = 8.0D;
	/** The cadence a beat's Temper band is read at: the string's own spacing. */
	public static final int CADENCE = MIN_GAP_TICKS;

	/** What a flurry does this tick. */
	public enum Burst {
		/** It flies on. */
		NONE,
		/** It bursts on the first body its box touches. */
		BODY,
		/** It bursts on a block. */
		BLOCK,
		/** Its life is spent: it bursts where it stops. */
		SPENT
	}

	private RimeStringRules() {
	}

	/**
	 * The beat a tap throws, {@code sinceLast} ticks after the last beat (which was {@code lastBeat}, 0 with none):
	 * 1 to {@link #BEATS}, or 0 when the tap is dropped (too soon, or in the rest after the fan).
	 */
	public static int next(int lastBeat, long sinceLast) {
		if (lastBeat <= 0) return 1;
		if (sinceLast < MIN_GAP_TICKS) return 0;
		return lastBeat < BEATS && sinceLast <= MAX_GAP_TICKS ? lastBeat + 1 : 1;
	}

	/** Whether {@code beat} is the fan. */
	public static boolean fan(int beat) {
		return beat == BEATS;
	}

	/** The yaw offsets, in degrees, of the flurries {@code beat} throws: one down the look, or the fan's three. */
	public static double[] spread(int beat) {
		return fan(beat) ? new double[] {-FAN_SPREAD_DEGREES, 0.0D, FAN_SPREAD_DEGREES} : new double[] {0.0D};
	}

	/** The splash round each burst of {@code beat}. */
	public static double splash(int beat) {
		return fan(beat) ? FAN_SPLASH_RADIUS : SPLASH_RADIUS;
	}

	/** Blood {@code beat} costs before the ledger. */
	public static double price(int beat) {
		return fan(beat) ? FAN_ML : BEAT_ML;
	}

	/** Ordinary uses a paid beat credits: one a whole string, on its fan. */
	public static int creditedUses(int beat) {
		return fan(beat) ? 1 : 0;
	}

	/** The flurry's half-width {@code age} ticks after launch: it opens from launch to its burst. */
	public static double box(int age) {
		double t = Math.max(0.0D, Math.min(1.0D, age / (double) FLURRY_LIFE_TICKS));
		return BOX_AT_LAUNCH + (BOX_AT_BURST - BOX_AT_LAUNCH) * t;
	}

	/** The furthest a flurry flies before its life is spent. */
	public static double reach() {
		return FLURRY_SPEED * FLURRY_LIFE_TICKS;
	}

	/**
	 * What a flurry does on the tick it reaches {@code age}: it bursts on whichever it meets first along this tick's
	 * flight, a body ({@code bodyAt} blocks along) or a block ({@code blockAt}), either infinite when there is none, and
	 * otherwise once its life is spent.
	 */
	public static Burst burst(double bodyAt, double blockAt, int age) {
		boolean body = Double.isFinite(bodyAt), block = Double.isFinite(blockAt);
		if (body && (!block || bodyAt <= blockAt)) return Burst.BODY;
		if (block) return Burst.BLOCK;
		return age >= FLURRY_LIFE_TICKS ? Burst.SPENT : Burst.NONE;
	}

	/** The Rime a splash lays on a body, one more when it is wet. */
	public static int rime(boolean wet) {
		return SPLASH_RIME + (wet ? WET_RIME_BONUS : 0);
	}

	/** Whether a point {@code distance} from a burst's centre to a body's box lies inside a splash of {@code radius}. */
	public static boolean inSplash(double distance, double radius) {
		return distance <= radius;
	}

	/**
	 * Whether the tap is taken at all: true for a beat, a dropped tap, a tap in the rest and a fizzle short of blood, so a
	 * mashed click never falls through to the plain whip; false only when the owner is not known.
	 */
	public static boolean taken(boolean ownerKnown) {
		return ownerKnown;
	}
}

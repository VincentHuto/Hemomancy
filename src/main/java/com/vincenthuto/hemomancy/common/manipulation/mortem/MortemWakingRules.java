package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;

/**
 * Mortem blood woken (ground blood, stage 3): its numbers and the pure maths of its three reactions. Slight rots the
 * pool where it lies into a bed of mold and small caps that lays Necrosis on what stands in it; middle sends mold over
 * the nearest enemy, and the next hit that body takes from anyone reopens the tick after, once, as woken blood and more
 * Necrosis; major sends a fruiting body to ride the nearest enemy, wounding it in pulses, and if its host dies while it
 * rides, its spores seed the enemies round it, once: a seeded body never seeds.
 */
public final class MortemWakingRules {
	private MortemWakingRules() {
	}

	/** Slight: how long the pool rots, how often it touches what stands in it, and how long that Necrosis lasts. */
	public static final int ROT_TICKS = 100;
	public static final int ROT_GAP = 20;
	public static final int ROT_NECROSIS_TICKS = 160;

	/** Middle: how long the mold keeps its body, what the reopening deals, and the Necrosis it lays. */
	public static final int MOLD_TICKS = 100;
	public static final float REOPEN_DAMAGE = 3.0F;
	public static final int REOPEN_NECROSIS_TICKS = 160;
	/** A hit reopens the wound this many ticks after it lands. */
	public static final int REOPEN_DELAY = 1;

	/** Major: how long the fruiting body rides, and how many pulses it wounds its host in, one every {@link #PULSE_GAP}. */
	public static final int FRUIT_TICKS = 120;
	public static final int PULSES = 6;
	public static final int PULSE_GAP = FRUIT_TICKS / PULSES;
	/** A host that dies while ridden seeds the enemies this near it: Necrosis and this damage, once. */
	public static final double SEED_REACH = 4.0D;
	public static final float SEED_DAMAGE = 3.0F;
	public static final int SEED_NECROSIS_TICKS = 160;
	/** How long a seeded body is remembered as seeded, so a fruiting body riding it later does not seed again. */
	public static final int SEEDED_MEMORY_TICKS = 1200;

	/** The most molded bodies and fruiting bodies one spiller keeps at once; past it the oldest is let go. */
	public static final int MOST_MOLDS = 8;
	public static final int MOST_FRUITS = 8;

	/** How long each look lasts on a client. */
	public static final int TURN_LOOK_TICKS = 24, TOUCH_LOOK_TICKS = 16, REOPEN_LOOK_TICKS = 22, SEED_LOOK_TICKS = 30,
			FALL_LOOK_TICKS = 26;

	/** One pulse of a fruiting body carried out of a pool of {@code ml}: the major's damage shared over its pulses. */
	public static float pulse(float ml) {
		return SympathyRules.majorDamage(ml) / PULSES;
	}

	/** How many enemies a host that dies under a fruiting body from a pool of {@code ml} seeds. */
	public static int seeds(float ml) {
		return SympathyRules.majorTargets(ml);
	}

	/** Whether a fruiting body {@code age} ticks into its ride, having pulsed {@code done} times, pulses now. */
	public static boolean pulsesNow(long age, int done) {
		return done < PULSES && age >= (long) (done + 1) * PULSE_GAP;
	}

	/** Whether a reopening marked to land at {@code due} lands at {@code now}. */
	public static boolean reopens(long due, long now) {
		return due >= 0L && now >= due;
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

	/** {@code WOKEN_ROT}'s count for Necrosis laid on a body standing in the rot. */
	public static final int TOUCH_CUE = 7;

	/** Whether a {@code WOKEN_ROT} count is a body touched rather than the turn. */
	public static boolean touchCue(int count) {
		return count == TOUCH_CUE;
	}

	/** {@code FRUIT_SEED}'s count: 1 for spores carried to a neighbour, 2 for the fruiting body falling with its host. */
	public static final int SEEDING = 1, FALLING = 2;
}

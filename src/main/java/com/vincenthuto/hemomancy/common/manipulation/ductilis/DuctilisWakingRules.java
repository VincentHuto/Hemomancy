package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;

/**
 * Ductilis blood woken (ground blood, stage 3): its numbers and the pure maths of its three reactions. Slight turns the
 * pool live: whatever enemy stands in it takes a level of Disrupted once a gap, and while it lies turned it counts as a
 * conductor for Ductilis's own moves; middle arcs from the pool to the nearest enemy and on to one more near it, a body
 * already carrying Lodestone or charge passing it one jump further; major sends an impulse jumping enemy to enemy, which
 * breaks each one's attack and paralyses a body already at a full stack. No conduction network is started: the arcs are
 * looks over woken damage.
 */
public final class DuctilisWakingRules {
	private DuctilisWakingRules() {
	}

	/** Slight: how long the pool lies live, how often it shocks what stands in it, and the levels each shock lays. */
	public static final int LIVE_TICKS = 100;
	public static final int SHOCK_GAP = 20;
	public static final int SHOCK_LEVELS = 1;

	/** Middle: what the arc deals and lays on each body, and how many jumps it makes past the first body. */
	public static final float ARC_DAMAGE = 3.0F;
	public static final int ARC_LEVELS = 1;
	public static final int ARC_JUMPS = 1;
	/** How far from the body it left a jump may reach, in blocks. */
	public static final double JUMP_REACH = SympathyRules.REACH;
	/** The most bodies one arc strikes, however many conduct it on. */
	public static final int MOST_ARCED = SympathyRules.MAX_TARGETS;
	/** Ticks between one leg of the arc being shown and the next (a look; every leg has already struck). */
	public static final int LEG_DELAY = 2;

	/** Major: the most bodies the impulse jumps to, and the ticks it takes to cross from one to the next. */
	public static final int IMPULSE_HOPS = 3;
	public static final int HOP_TICKS = 4;
	/** How long a body the impulse finds at a full stack of Disrupted is paralysed. */
	public static final int SEIZE_TICKS = 20;

	/** The most impulses one spiller keeps travelling at once; past it the oldest is let go. */
	public static final int MOST_IMPULSES = 8;

	/** How long each look lasts on a client. */
	public static final int TURN_LOOK_TICKS = 20, TOUCH_LOOK_TICKS = 12, ARC_LOOK_TICKS = 14, IMPULSE_LOOK_TICKS = 18;

	/**
	 * Whether the arc jumps on from its last body, having struck {@code struck} bodies of which {@code conductors} were
	 * already carrying Lodestone or charge: one jump past the first, one more for each conductor, never past
	 * {@link #MOST_ARCED}.
	 */
	public static boolean jumpsOn(int struck, int conductors) {
		return struck < Math.min(MOST_ARCED, 1 + ARC_JUMPS + Math.max(0, conductors));
	}

	/** How many bodies the major's impulse reaches from a pool of {@code ml}: up to three, never past the major's targets. */
	public static int hops(float ml) {
		return Math.min(IMPULSE_HOPS, SympathyRules.majorTargets(ml));
	}

	/** What the impulse deals each body, from a pool of {@code ml}: the whole of the major reaction's damage. */
	public static float impulseDamage(float ml) {
		return SympathyRules.majorDamage(ml);
	}

	/** Whether a body carrying {@code levels} of Disrupted, built at most to {@code cap}, is at its full stack. */
	public static boolean fullStack(int levels, int cap) {
		return cap > 0 && levels >= cap;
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

	/** {@code WOKEN_CURRENT}'s count for a shock climbing a body standing in the live pool. */
	public static final int TOUCH_CUE = 7;

	/** Whether a {@code WOKEN_CURRENT} count is a shock rather than the turn. */
	public static boolean touchCue(int count) {
		return count == TOUCH_CUE;
	}

	/** {@code NERVE_ARC}'s count for leg {@code leg} (0 leaves the pool, at most 7) with a look seed, and what a count carries. */
	public static int legCue(int leg, int seed) {
		return 1 + Math.max(0, Math.min(7, leg)) + 8 * Math.floorMod(seed, 1000);
	}

	public static int legOf(int count) {
		return Math.floorMod(count - 1, 8);
	}

	public static int legSeed(int count) {
		return Math.max(0, count - 1) / 8;
	}

	/**
	 * {@code WOKEN_IMPULSE}'s count: the hop (0 leaves the pool), a flag when the cue is the impulse arriving in its body
	 * rather than crossing to it, and a flag when it arrived to find the body at a full stack and seized it.
	 */
	public static final int ARRIVED = 16, SEIZED = 32;

	public static int impulseCue(int hop, boolean arrived, boolean seized) {
		return 1 + Math.max(0, Math.min(ARRIVED - 2, hop)) + (arrived ? ARRIVED : 0) + (seized ? SEIZED : 0);
	}

	public static int hopOf(int count) {
		return Math.max(0, (count & (ARRIVED - 1)) - 1);
	}

	public static boolean arrived(int count) {
		return (count & ARRIVED) != 0;
	}

	public static boolean seized(int count) {
		return (count & SEIZED) != 0;
	}
}

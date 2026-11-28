package com.vincenthuto.hemomancy.common.manipulation.ductilis;

/**
 * Ductilis's charge (the owner's ruling of 2026-11-27): one stacking state, Disrupted, and the arc that jumps from a
 * charged body to the bodies near it. Pure; {@code SchoolStates} lays the levels, {@code SchoolHitHelper} runs the arc.
 * Every number here is a first value (play-and-tune rows in {@code docs/OPEN_QUESTIONS.md}).
 */
public final class DuctilisChargeRules {
	private DuctilisChargeRules() {
	}

	/** How long Disrupted holds; each landed level refreshes it. */
	public static final int DURATION_TICKS = 120;
	/** The short interrupt each new level gives, as the old 10-tick Disrupted did. */
	public static final int INTERRUPT_TICKS = 10;
	/** What each level takes off the body's attack and cast pace. */
	public static final float SLOW_PER_LEVEL = 0.15F;

	/** How many bodies one arc reaches from a body that is not yet full. */
	public static final int ARC_TARGETS = 3;
	/** What a full conductor adds to that. */
	public static final int FULL_CONDUCTOR_BONUS = 1;
	/** How far the arc reaches from the charged body. */
	public static final double ARC_RADIUS = 5.0D;
	/** What one arc deals to each body it reaches (a full Phantasmal set's is {@code SchoolReactionRules.WEARER_ARC_DAMAGE}). */
	public static final float ARC_DAMAGE = 2.0F;
	/** One charged body arcs no sooner than this after its last arc, so a held channel does not arc every pulse. */
	public static final int ARC_PACE_TICKS = 15;
	/** The levels an arc lays on each body it reaches. */
	public static final int ARC_LEVELS = 1;

	/** The levels the Conductive Mark's R cast lays at once. */
	public static final int MARK_LEVELS = 2;
	/** What the Conductive Mark's own arc deals to each body it reaches. */
	public static final float MARK_ARC_DAMAGE = 4.0F;

	/** How long reaching full stack paralyses (held to 20 on a player by {@code DuctilisRules.paralysisDuration}). */
	public static final int FULL_PARALYSIS_TICKS = 30;
	/** One body is paralysed by its full stack no more than once in this long. */
	public static final int FULL_PARALYSIS_GAP_TICKS = 100;

	/** What is left of the body's attack and cast pace at {@code levels}: 1 with none, 0.55 at three, 0.25 at five. */
	public static float pace(int levels) {
		return Math.max(0.0F, 1.0F - SLOW_PER_LEVEL * Math.clamp(levels, 0, 5));
	}

	/** A cast cooldown stretched by the slow: a body at {@code levels} casts at {@link #pace} its usual rate. */
	public static long stretchCooldown(long ticks, int levels) {
		float pace = pace(levels);
		return pace <= 0 ? ticks : Math.round(ticks / (double) pace);
	}

	/**
	 * A mob's swing under the slow: each swing adds the level's slow to a debt, and a swing that brings the debt to 1
	 * is lost and pays it down, so a body at {@code levels} lands {@link #pace} of its swings.
	 */
	public record Swing(float debt, boolean lost) {
	}

	public static Swing swing(float debt, int levels) {
		float next = Math.max(0.0F, debt) + (1.0F - pace(levels));
		return next >= 1.0F ? new Swing(next - 1.0F, true) : new Swing(next, false);
	}

	/** Whether a body whose last new level landed at {@code lastLevel} is still in that level's interrupt. */
	public static boolean interrupted(long now, long lastLevel) {
		return now >= lastLevel && now - lastLevel < INTERRUPT_TICKS;
	}

	/** Whether {@code levels} is a full stack for a caster held to {@code cap}. */
	public static boolean full(int levels, int cap) {
		return levels >= cap;
	}

	/** How many bodies an arc from a body at {@code levels} reaches, for a caster held to {@code cap}. */
	public static int arcTargets(int levels, int cap) {
		return ARC_TARGETS + (full(levels, cap) ? FULL_CONDUCTOR_BONUS : 0);
	}

	/** Whether a body that last arced at {@code lastArc} (or -1) may arc again at {@code now}. */
	public static boolean arcReady(long now, long lastArc) {
		return lastArc < 0 || now - lastArc >= ARC_PACE_TICKS;
	}

	/**
	 * Whether going from {@code before} to {@code after} levels paralyses: it reaches a full stack for {@code cap}, and the
	 * body was last paralysed by its stack at {@code lastParalysis} (or -1) no sooner than the gap ago.
	 */
	public static boolean paralysesOnReaching(int before, int after, int cap, long now, long lastParalysis) {
		return !full(before, cap) && full(after, cap)
				&& (lastParalysis < 0 || now - lastParalysis >= FULL_PARALYSIS_GAP_TICKS);
	}
}

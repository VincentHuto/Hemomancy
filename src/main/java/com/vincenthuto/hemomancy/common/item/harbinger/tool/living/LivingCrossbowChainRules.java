package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;

/**
 * The Living Crossbow's chain: three hops of falling damage from the bolt's body, and its finisher (weapon forms in the
 * moveset, 2026-11-28). A Disrupted body the chain reaches conducts it: the chain takes a Disrupted body before a plain
 * one in range, the body's Disrupted is spent, and the chain goes one hop further for each level it carried. Every hop
 * past the plain three jumps only along Disrupted bodies, and a hop onto a Disrupted body never lands softer than
 * {@link #CONDUCTED_HOP_MULTIPLIER}.
 */
public final class LivingCrossbowChainRules {
	public static final int MAX_HOPS = 3;
	public static final double HOP_RANGE = 5.0D;
	private static final float[] DAMAGE_MULTIPLIERS = {0.75F, 0.50F, 0.25F};
	/** The hops a Disrupted body adds to the chain for each of its levels. */
	public static final int HOPS_PER_DISRUPTED_LEVEL = 1;
	/** The most hops a chain makes however much Disrupted it runs along. */
	public static final int MAX_CHAIN_HOPS = 8;
	/** The least share of the bolt's damage a hop onto a Disrupted body lands. */
	public static final float CONDUCTED_HOP_MULTIPLIER = 0.50F;

	private LivingCrossbowChainRules() { }

	/** {@code disrupted} is the body's Disrupted levels before the chain reached it; 0 for a plain body. */
	public record Candidate(UUID id, double x, double y, double z, boolean hostile, boolean visible, int disrupted) {
		public Candidate(UUID id, double x, double y, double z, boolean hostile, boolean visible) {
			this(id, x, y, z, hostile, visible, 0);
		}

		private double distanceSquared(double fromX, double fromY, double fromZ) {
			double dx = x - fromX;
			double dy = y - fromY;
			double dz = z - fromZ;
			return dx * dx + dy * dy + dz * dz;
		}

		public boolean conducts() {
			return disrupted > 0;
		}
	}

	/** The plain chain's falloff: 75, 50 and 25 percent, nothing past the third hop. */
	public static float damageForHop(float initialDamage, int hop) {
		return hop >= 0 && hop < DAMAGE_MULTIPLIERS.length
				? Math.max(0.0F, initialDamage) * DAMAGE_MULTIPLIERS[hop]
				: 0.0F;
	}

	/**
	 * What hop {@code hop} lands: the plain falloff, the last step of it for a hop past the third, and at least
	 * {@link #CONDUCTED_HOP_MULTIPLIER} of the bolt's damage on a Disrupted body.
	 */
	public static float chainDamage(float initialDamage, int hop, boolean conducted) {
		if (hop < 0) return 0.0F;
		float share = DAMAGE_MULTIPLIERS[Math.min(hop, DAMAGE_MULTIPLIERS.length - 1)];
		if (conducted) share = Math.max(share, CONDUCTED_HOP_MULTIPLIER);
		return Math.max(0.0F, initialDamage) * share;
	}

	/** The chain's hops once a body carrying {@code disruptedLevels} conducts it; never past {@link #MAX_CHAIN_HOPS}. */
	public static int hopBudget(int budget, int disruptedLevels) {
		int added = Math.max(0, disruptedLevels) * HOPS_PER_DISRUPTED_LEVEL;
		return Math.min(MAX_CHAIN_HOPS, Math.max(0, budget) + added);
	}

	/** The nerve burst's size on a conducting body: it grows with the levels spent. */
	public static double conductCueRadius(int levels) {
		return 1.4D + 0.4D * Math.min(5, Math.max(1, levels));
	}

	/** The ring of current at a conducting body's feet: it grows with the levels spent. */
	public static double conductRingRadius(int levels) {
		return 2.4D + 0.6D * Math.min(5, Math.max(1, levels));
	}

	/**
	 * Ticks between one hop's cue and the next (the follow-up of 2026-11-28): the hops strike at once, but each is shown a
	 * beat after the one before, so the chain is seen to run body to body.
	 */
	public static final int HOP_CUE_TICKS = 3;

	/** The Ductilis impact burst's size on a conducting body (the school's cast impact, at its heaviest weight). */
	public static double conductImpactRadius(int levels) {
		return Math.min(2.2D, 1.6D + 0.2D * Math.max(1, levels));
	}

	/** The sound of a conducting body, climbing a little with each hop along the chain. */
	public static float conductPitch(int hop) {
		return 0.9F + 0.08F * Math.min(8, Math.max(0, hop + 1));
	}

	/** Whether hop {@code hop} is one the Disrupted bodies bought, so it may only land on another Disrupted body. */
	public static boolean onlyAlongDisrupted(int hop) {
		return hop >= MAX_HOPS;
	}

	@Nullable
	public static Candidate nextHop(Collection<Candidate> candidates, double x, double y, double z,
			Set<UUID> visited) {
		return nextHop(candidates, x, y, z, visited, false);
	}

	/**
	 * The nearest visible, unvisited hostile body within {@link #HOP_RANGE}, a Disrupted one before any plain one; with
	 * {@code onlyDisrupted}, a Disrupted one or none.
	 */
	@Nullable
	public static Candidate nextHop(Collection<Candidate> candidates, double x, double y, double z,
			Set<UUID> visited, boolean onlyDisrupted) {
		double rangeSquared = HOP_RANGE * HOP_RANGE;
		return candidates.stream()
				.filter(candidate -> candidate.hostile && candidate.visible && !visited.contains(candidate.id))
				.filter(candidate -> !onlyDisrupted || candidate.conducts())
				.filter(candidate -> candidate.distanceSquared(x, y, z) <= rangeSquared)
				.min(Comparator.comparing((Candidate candidate) -> !candidate.conducts())
						.thenComparingDouble((Candidate candidate) -> candidate.distanceSquared(x, y, z))
						.thenComparing(Candidate::id))
				.orElse(null);
	}
}

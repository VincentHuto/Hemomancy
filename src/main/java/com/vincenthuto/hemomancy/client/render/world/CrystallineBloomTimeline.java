package com.vincenthuto.hemomancy.client.render.world;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * Crystalline Bloom's look (Congeatio's Rime spender, blood moveset stage 3) as plain numbers, on each spent body: the
 * cracks open under its feet (0 to 4 ticks, easeInOutCubic), the spars of frozen blood erupt from its torso (4 to 8,
 * an overshoot), hold (8 to 12), then crack and drop, fraying downward (12 to 24): the ice falls, against the
 * blood's usual upward drift. Two spars a Rime level spent. Ticks, no Minecraft types.
 */
final class CrystallineBloomTimeline {
	static final double CRACK_END = 4.0D, ERUPT_END = 8.0D, HOLD_END = 12.0D, FALL_END = 24.0D;
	/** Spars a level spent, and the most one body shows. */
	static final int SPARS_PER_LEVEL = 2, MOST_SPARS = 10;
	/** Cracks round the feet. */
	static final int CRACKS = 7;

	private CrystallineBloomTimeline() {
	}

	/** Spars for {@code levels} spent (at least one level). */
	static int spars(int levels) {
		return Math.min(MOST_SPARS, Math.max(1, levels) * SPARS_PER_LEVEL);
	}

	/** How far the cracks have opened, 0 to 1. */
	static double cracks(double age) {
		return HemoEasing.easeInOutCubic(HemoEasing.clamp01(age / CRACK_END));
	}

	/** How far the spars stand out, 0 to a little past 1 at the end of the eruption, then 1 through the hold. */
	static double erupt(double age) {
		if (age <= CRACK_END) return 0;
		if (age >= ERUPT_END) return 1;
		return overshoot((age - CRACK_END) / (ERUPT_END - CRACK_END));
	}

	/** How far the spars have broken and fallen, 0 through the hold to 1 at the end. */
	static double fall(double age) {
		return HemoEasing.easeInCubic(HemoEasing.clamp01((age - HOLD_END) / (FALL_END - HOLD_END)));
	}

	/** The presence of the whole bloom: whole until the fall, gone by its end. */
	static double presence(double age) {
		return 1 - HemoEasing.smoothstep(HemoEasing.clamp01((age - HOLD_END - 4.0D) / (FALL_END - HOLD_END - 4.0D)));
	}

	/** A rise past 1 that settles back on it (an ease-out with overshoot): 0 at 0, about 1.1 at its peak, 1 at 1. */
	private static double overshoot(double t) {
		double u = Math.max(0, Math.min(1, t)) - 1;
		return 1 + 2.70158D * u * u * u + 1.70158D * u * u;
	}
}

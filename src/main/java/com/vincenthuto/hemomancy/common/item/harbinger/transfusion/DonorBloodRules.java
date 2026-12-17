package com.vincenthuto.hemomancy.common.item.harbinger.transfusion;

import com.vincenthuto.hemomancy.common.tile.CoagulationRules;

/**
 * The numbers of the blood a transfusion donor carries. A Vellum Transfusion Sac is dead: what it holds clots by
 * {@link CoagulationRules} from the moment it was filled. An Engorged Tick is alive: its blood never clots, and it
 * eats {@link #TICK_UPKEEP_ML_PER_DAY} of it a day; a tick that has been empty a full day is dead. Filling from a kept
 * creature costs it {@link #VIGOR_PER_100_ML} Vigor for each 100 mL.
 */
public final class DonorBloodRules {
	/** A sac holds a full day's drip. */
	public static final double SAC_ML = 500.0D;
	/** A tick holds half of one. */
	public static final double TICK_ML = 250.0D;
	/** What a tick eats of its load a day: the wild tick's bite, at a day's pace. */
	public static final double TICK_UPKEEP_ML_PER_DAY = 25.0D;
	/** The Vigor a kept creature pays for each 100 mL drawn into a sac, a tick or a line. */
	public static final double VIGOR_PER_100_ML = 5.0D;
	/** An empty tick dies this long after its stamp. */
	public static final long TICK_STARVE_TICKS = 24_000L;
	/** The health a tick's bite takes from a creature. */
	public static final float TICK_HEALTH_COST = 4.0F;

	private static final double DAY_TICKS = 24_000.0D;

	private DonorBloodRules() {
	}

	/** What is still fresh of {@code ml} filled at {@code stamp}, read at {@code now}. */
	public static double sacFreshMl(double ml, long stamp, long now) {
		return Math.max(0.0D, ml) * CoagulationRules.freshFraction(now - stamp);
	}

	/** What a tick carrying {@code ml} at {@code stamp} still carries at {@code now}, after eating its share. */
	public static double tickMl(double ml, long stamp, long now) {
		long elapsed = Math.max(0L, now - stamp);
		return Math.max(0.0D, ml - TICK_UPKEEP_ML_PER_DAY * elapsed / DAY_TICKS);
	}

	/** Whether a tick carrying {@code mlNow} is empty and a day past its stamp. */
	public static boolean tickStarved(double mlNow, long stamp, long now) {
		return mlNow <= 0.0D && now - stamp >= TICK_STARVE_TICKS;
	}

	/** The Vigor {@code ml} drawn from a kept creature costs it. */
	public static double vigorCost(double ml) {
		return VIGOR_PER_100_ML * Math.max(0.0D, ml) / 100.0D;
	}
}

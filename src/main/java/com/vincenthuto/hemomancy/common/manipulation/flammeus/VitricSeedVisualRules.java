package com.vincenthuto.hemomancy.common.manipulation.flammeus;

/**
 * Pure rules for the vitric seed's looks (blood moveset, stage 3), read by {@code VitricSeedGeometry}: the bead forming
 * and swelling with its charge, its spines, the quickening core, the annealed core's tick, and the burst's flash, flying
 * spines and fray. The counts are {@link VitricSeedRules#seedCue} and {@link VitricSeedRules#burstCue}.
 */
public final class VitricSeedVisualRules {
	/** The bead forms over these ticks from its first cue. */
	public static final int FORM_END = 4;
	/** The bead's radius with no charge and at full. */
	public static final double MIN_RADIUS = 0.2D, MAX_RADIUS = 0.75D;
	/** Spines on the bead with no pulse, and what each pulse adds. */
	public static final int SPINES = 4, SPINES_PER_PULSE = 2;
	/** The burst: the flash, the spines flying out, and the fray. */
	public static final int FLASH_END = 3, SPINES_END = 12, BURST_END = VitricSeedRules.BURST_TICKS;
	/** The tether's sag, as a share of its length. */
	public static final double SAG = 0.12D;

	private VitricSeedVisualRules() {
	}

	/** Whole pulses a seed cue's count carries, 0 to 4. */
	public static int pulses(int count) {
		return Math.max(0, Math.min(4, (count - 1) % 8));
	}

	/** Whether a seed cue's count says the seed is annealed. */
	public static boolean annealed(int count) {
		return count > 8;
	}

	/** Whole pulses a burst cue's count carries. */
	public static int burstPulses(int count) {
		return Math.max(0, Math.min(4, (count - 1) % 8));
	}

	/** Whether the burst spent a burn (its count's 8). */
	public static boolean spent(int count) {
		return ((count - 1) & 8) != 0;
	}

	/** Whether the seed guttered out unblown (its count's 16). */
	public static boolean guttered(int count) {
		return ((count - 1) & 16) != 0;
	}

	/** The bead's radius at swell {@code swell} (0 to 1), grown in over its forming. */
	public static double radius(double swell, double age) {
		double form = Math.max(0.0D, Math.min(1.0D, age / FORM_END));
		return (MIN_RADIUS + (MAX_RADIUS - MIN_RADIUS) * Math.max(0.0D, Math.min(1.0D, swell))) * form;
	}

	/** The core's beat: a quicker pulse toward full charge, 0 to 1. */
	public static double beat(double swell, double time) {
		double rate = 0.2D + 0.6D * Math.max(0.0D, Math.min(1.0D, swell));
		return Math.pow(Math.max(0.0D, Math.sin(time * rate)), 4);
	}

	/** An annealed core's tick: a flash once a {@link VitricSeedRules#CORE_TICK}, fading over three ticks. */
	public static double tick(double time) {
		double since = time % VitricSeedRules.CORE_TICK;
		return since < 3 ? 1.0D - since / 3.0D : 0.0D;
	}

	public static int spines(int pulses) {
		return SPINES + SPINES_PER_PULSE * Math.max(0, Math.min(4, pulses));
	}

	/** A spine's length off a bead of {@code radius} at swell {@code swell}. */
	public static double spineLength(double radius, double swell) {
		return radius * (0.5D + 1.2D * Math.max(0.0D, Math.min(1.0D, swell)));
	}

	/** How many spines a burst throws: fewer for a pop. */
	public static int burstSpines(int pulses) {
		return 5 + 3 * Math.max(0, Math.min(4, pulses));
	}

	/** How far the burst's spines have flown {@code age} ticks in, 0 to 1. */
	public static double flown(double age) {
		if (age <= FLASH_END) return 0.0D;
		double t = Math.min(1.0D, (age - FLASH_END) / (SPINES_END - FLASH_END));
		return 1.0D - Math.pow(1.0D - t, 3);
	}

	/** How far the burst has frayed, 0 to 1. */
	public static double frayed(double age) {
		return Math.max(0.0D, Math.min(1.0D, (age - SPINES_END) / (BURST_END - SPINES_END)));
	}

	/** The flash, bright at the blow and gone by the flash's end. */
	public static double flash(double age) {
		return Math.max(0.0D, 1.0D - age / FLASH_END);
	}
}

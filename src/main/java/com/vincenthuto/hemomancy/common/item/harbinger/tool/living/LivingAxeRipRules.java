package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

/**
 * The Living Axe's finisher (weapon forms in the moveset, the owner's table of 2026-11-28): an unleashed swing, the
 * Axe's heavy, rips every lodged needle out of a needled body it strikes, for damage a needle. Lodestone stays for the
 * rest of its time; only the needles are spent. Pure numbers; {@link LivingFormFinishers} reads the body.
 */
public final class LivingAxeRipRules {
	/** The Axe's own ability, as its swing carries it. */
	public static final String AXE_ABILITY = "living_axe";
	/** What each ripped needle adds to the swing. */
	public static final float RIP_PER_NEEDLE = 3.0F;
	/** The rip's cue: its reach from this base, this much more a needle, and its life. */
	public static final double RADIUS_BASE = 1.0D, RADIUS_PER_NEEDLE = 0.35D;
	public static final int VISUAL_TICKS = 20;
	/** The blood torn out with the needles: its reach a needle, and the spray's count a needle. */
	public static final double SPRAY_PER_NEEDLE = 0.45D;
	public static final int SPRAY_COUNT_PER_NEEDLE = 6;

	private LivingAxeRipRules() {
	}

	/** Whether a body carrying {@code needles} gives the swing anything to rip. */
	public static boolean rips(int needles) {
		return needles >= 1;
	}

	/** The rip's bonus for {@code needles} ripped out. */
	public static float ripDamage(int needles) {
		return RIP_PER_NEEDLE * Math.max(0, needles);
	}

	/** The rip cue's reach for {@code needles} ripped out. */
	public static double impactRadius(int needles) {
		return RADIUS_BASE + RADIUS_PER_NEEDLE * Math.max(0, needles);
	}
}

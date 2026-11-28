package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import net.minecraft.util.Mth;

public final class LivingSpearLuxRules {
	public static final int MIN_LIGHT = 10;
	public static final float DAMAGE_THRESHOLD = 30.0F;
	public static final double BLAST_RADIUS = 5.0D;
	public static final float BLAST_DAMAGE = 8.0F;
	public static final int ILLUMINATION_TICKS = 200;
	/**
	 * The lunge's finisher (weapon forms in the moveset, 2026-11-28): the light an Illuminated body carries, spent as the
	 * lunge passes through it, strikes for the lunge's own damage and this much more.
	 */
	public static final float LUNGE_LIGHT_STRIKE = 6.0F;
	/** The most Illuminated bodies one lunge passes through; the next one stops it as a plain body does. */
	public static final int LUNGE_MAX_PASSES = 4;
	/** The flare a spent light leaves on the body, and how long it hangs. */
	public static final double LUNGE_FLARE_RADIUS = 1.8D;
	public static final int LUNGE_FLARE_TICKS = 16;

	private LivingSpearLuxRules() { }

	/** What the lunge strikes an Illuminated body for: its own damage and the light's. */
	public static float lungeStrike(float lungeDamage) {
		return Math.max(0.0F, lungeDamage) + LUNGE_LIGHT_STRIKE;
	}

	/** Whether the lunge passes through a body: it is lit and the lunge has passes left ({@code passed} so far). */
	public static boolean lungePasses(boolean illuminated, int passed) {
		return illuminated && passed < LUNGE_MAX_PASSES;
	}

	public static boolean qualifies(int localBrightness, boolean illuminated) {
		return localBrightness >= MIN_LIGHT || illuminated;
	}

	public static float addCharge(float current, float dealtDamage, boolean qualifies) {
		if (!qualifies || dealtDamage <= 0.0F) return Mth.clamp(current, 0.0F, DAMAGE_THRESHOLD);
		return Mth.clamp(current + dealtDamage, 0.0F, DAMAGE_THRESHOLD);
	}

	public static float chargeFraction(float charge) {
		return Mth.clamp(charge / DAMAGE_THRESHOLD, 0.0F, 1.0F);
	}

	public static boolean shouldBurst(float charge, float attackStrength, boolean successfulHit) {
		return successfulHit && charge >= DAMAGE_THRESHOLD && attackStrength >= 0.999F;
	}
}

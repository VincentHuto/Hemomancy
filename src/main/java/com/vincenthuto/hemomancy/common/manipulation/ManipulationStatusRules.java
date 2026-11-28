package com.vincenthuto.hemomancy.common.manipulation;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;

import javax.annotation.Nullable;

public final class ManipulationStatusRules {

	public static final float INSATIABLE_HEAL_MULTIPLIER = 0.25F;
	public static final int INSATIABLE_FOOD_HUNGER_TICKS = 160;
	public static final int INSATIABLE_FOOD_HUNGER_AMPLIFIER = 1;
	public static final float INSATIABLE_FOOD_EXHAUSTION = 8.0F;

	public static final int GRAVE_DEBT_TICKS = 180;
	public static final float GRAVE_DEBT_HEALTH_FRACTION = 0.25F;
	public static final double GRAVE_DEBT_RADIUS = 4.0D;
	public static final float GRAVE_DEBT_BURST_DAMAGE = 5.0F;
	/** Share of the blood paid for the mark that the caster's own kill returns (LP-7). */
	public static final double GRAVE_DEBT_REFUND_FRACTION = 0.6D;

	public static final int IRON_RETORT_TICKS = 60;
	public static final float IRON_RETORT_DAMAGE_MULTIPLIER = 0.5F;
	public static final float IRON_RETORT_DAMAGE = 4.0F;

	public static final int SANGUINE_MAGNETISM_TICKS = 120;
	public static final double SANGUINE_MAGNETISM_RADIUS = 8.0D;
	public static final double SANGUINE_MAGNETISM_PIN_RADIUS = 1.3D;

	private ManipulationStatusRules() {
	}

	public static boolean crossedGraveDebtThreshold(float previousHealth, float currentHealth, float maxHealth) {
		float threshold = maxHealth * GRAVE_DEBT_HEALTH_FRACTION;
		return previousHealth > threshold && currentHealth <= threshold;
	}

	/** What a Grave Debt death returns: 60% of the blood paid for the mark, and only on the caster's own kill. */
	public static double graveDebtRefund(double paid, boolean casterHasKill) {
		return casterHasKill && paid > 0.0D ? paid * GRAVE_DEBT_REFUND_FRACTION : 0.0D;
	}

	public static boolean canMagnetize(boolean hostile, boolean allied, boolean owner) {
		return hostile && !allied && !owner;
	}
}

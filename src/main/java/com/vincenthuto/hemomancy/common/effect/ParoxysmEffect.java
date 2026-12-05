package com.vincenthuto.hemomancy.common.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Paroxysm (the humoral constitution): a crisis body's full pool taking over. It does nothing on its own tick; while
 * it lasts {@code HumoralParoxysm} opens the dominant schools, and when it ends they vent.
 */
public final class ParoxysmEffect extends MobEffect {
	public ParoxysmEffect(MobEffectCategory category, int color) {
		super(category, color);
	}
}

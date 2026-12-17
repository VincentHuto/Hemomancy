package com.vincenthuto.hemomancy.common.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.EffectCure;

import java.util.Set;

/**
 * Assimilating (Temperament transfusion, TI-4): the body taking in a donor's blood after a sitting. It does nothing on
 * its own tick; while it lasts the blood regeneration tick skips the body's base income and the settling step reads no
 * coction, and the Transfusion Chair will not open another line. Only time or death ends it: not milk, not a totem.
 */
public final class AssimilatingEffect extends MobEffect {
	public AssimilatingEffect(MobEffectCategory category, int color) {
		super(category, color);
	}

	@Override
	public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
		// No cures: the five minutes are the transfusion's time cost.
	}
}

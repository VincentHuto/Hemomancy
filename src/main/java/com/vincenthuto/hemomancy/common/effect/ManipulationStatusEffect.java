package com.vincenthuto.hemomancy.common.effect;

import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

public class ManipulationStatusEffect extends MobEffect {
	private final String id;
	private int modifierLevels = Integer.MAX_VALUE;

	public ManipulationStatusEffect(String id, MobEffectCategory category, int color) {
		super(category, color);
		this.id = id;
	}

	/** Holds the effect's attribute modifiers at {@code levels}: deeper levels still count, but weigh no more. */
	public ManipulationStatusEffect modifiersStopAt(int levels) {
		this.modifierLevels = Math.max(1, levels);
		return this;
	}

	@Override
	public void addAttributeModifiers(AttributeMap attributes, int amplifier) {
		super.addAttributeModifiers(attributes, Math.min(amplifier, modifierLevels - 1));
	}

	@Override
	public boolean applyEffectTick(LivingEntity entity, int amplifier) {
		return true;
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("effect.hemomancy." + id);
	}
}

package com.vincenthuto.hemomancy.mixin.core;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a weapon-art strike land at full attack strength: its own wind-up stands in for vanilla's cooldown. */
@Mixin(LivingEntity.class)
public interface LivingEntityAttackStrengthAccessor {
	@Accessor("attackStrengthTicker")
	void hemomancy$setAttackStrengthTicker(int ticks);
}

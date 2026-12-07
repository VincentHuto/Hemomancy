package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * What a school's turned pool does to an enemy standing in it (ground blood, stage 2). The engine
 * ({@link SympathyService}) finds the bodies, every gap the school registered with {@link SympathyReactions#register},
 * and takes {@link SympathyRules#TURNED_TOUCH_ML} out of the pool as woken blood for each one it passes here. Damage is
 * {@link SympathyService#damage}, states go through {@code SchoolStates.apply}, as for a {@link WokenReaction}.
 */
@FunctionalInterface
public interface TurnedTouch {
	void touch(ServerLevel level, ServerPlayer spiller, BloodPool pool, LivingEntity enemy);
}

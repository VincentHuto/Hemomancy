package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * What a school's turned pool does for its own spiller standing in it (ground blood, stage 3), beside what its
 * {@link TurnedTouch} does to enemies. Optional, as the touch is: a school registers one with
 * {@link SympathyReactions#host(com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper, TurnedHost)}
 * from {@code ManipulationInit}, and the engine ({@link SympathyService}) calls it at each visit while the spiller's body
 * touches the pool ({@link SympathyRules#touches}). It spends nothing by itself; a host that takes blood takes it through
 * {@code BloodPools.take}.
 */
@FunctionalInterface
public interface TurnedHost {
	void stands(ServerLevel level, ServerPlayer spiller, BloodPool pool);
}

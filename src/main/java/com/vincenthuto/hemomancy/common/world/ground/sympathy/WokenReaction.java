package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * What one school's blood does when it wakes at one step (ground blood, stage 2). Each school registers its three in
 * {@code ManipulationInit} through {@link SympathyReactions#register}; the engine ({@link SympathyService}) rolls, finds
 * the enemies and takes what the reaction spent out of the pool as woken blood.
 *
 * <p>A reaction is not a cast: it charges and fills no Temper, grants no mastery and shifts no Temperament. Its damage is
 * {@link SympathyService#damage}, dealt with no {@code SchoolDamage} scope open, and its states are laid through
 * {@code SchoolStates.apply}, on enemies only.
 */
public interface WokenReaction {
	/** Whether this reaction waits for an enemy within {@link SympathyRules#REACH} of the pool. */
	boolean needsEnemy();

	/** Fires. Returns the mL it spent; 0 means it did nothing and the pool is untouched. */
	float wake(Waking waking);

	/**
	 * One waking: the level, the spiller, the pool as it lay at the roll, the enemies in reach (nearest first, at most
	 * {@link SympathyRules#MAX_TARGETS}; empty only for a reaction that needs none) and the roll's random.
	 */
	record Waking(ServerLevel level, ServerPlayer spiller, BloodPool pool, List<LivingEntity> enemies, RandomSource random) {
	}
}

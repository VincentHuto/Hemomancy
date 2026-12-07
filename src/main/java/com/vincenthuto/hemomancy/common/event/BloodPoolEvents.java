package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The server's bookkeeping for blood pools (ground blood, stage 1): a loaded chunk's pools join the session index and an
 * unloaded chunk's leave it, and each level sweeps its pools every {@link BloodPoolRules#SWEEP_TICKS}. Spilling is
 * {@code BloodSpillEvents}'.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class BloodPoolEvents {
	private BloodPoolEvents() {
	}

	@SubscribeEvent
	public static void onChunkLoad(ChunkEvent.Load event) {
		if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
			BloodPools.chunkLoaded(level, chunk);
		}
	}

	@SubscribeEvent
	public static void onChunkUnload(ChunkEvent.Unload event) {
		if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
			BloodPools.chunkUnloaded(level, chunk);
		}
	}

	@SubscribeEvent
	public static void onLevelTick(LevelTickEvent.Post event) {
		if (!(event.getLevel() instanceof ServerLevel level)) return;
		// A chunk that loaded since the last tick may have taken a spiller past the ceiling.
		BloodPools.enforceLoadedCeilings(level);
		if (level.getGameTime() % BloodPoolRules.SWEEP_TICKS == 0L) BloodPools.sweep(level);
	}
}

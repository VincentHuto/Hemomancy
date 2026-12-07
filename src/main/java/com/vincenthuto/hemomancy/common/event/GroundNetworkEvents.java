package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.world.ground.DarkFields;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The world's side of the ground network (core-loop Track 6). Blood a death or a bleed leaves on the ground is
 * {@link BloodSpillEvents}' (ground blood, stage 1). A crop beside a lit cold run does not grow: that is answered by the
 * one crop subscriber, {@link BloodFedGrowthEvents}. Each server level ticks its fields of dark ({@link DarkFields},
 * core-loop round two P8).
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class GroundNetworkEvents {
	private GroundNetworkEvents() {
	}

	@SubscribeEvent
	public static void onLevelTick(LevelTickEvent.Post event) {
		if (event.getLevel() instanceof ServerLevel level) DarkFields.tick(level);
	}
}

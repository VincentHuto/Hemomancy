package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Plays every wielder's weapon-art move once per server tick, so a move runs whether or not its player is ticked. */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class WeaponArtEvents {
	private WeaponArtEvents() {
	}

	@SubscribeEvent
	public static void serverTick(ServerTickEvent.Post event) {
		WeaponArtService.tickAll();
	}
}

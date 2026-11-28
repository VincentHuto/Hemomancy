package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * A player who leaves with a Staff Cradle open gets their Staff back before their data is saved, so it leaves with
 * them. (Every other exit, the menu closing, the block breaking, death, distance and unloading, goes through the
 * Cradle itself.)
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class StaffCradleEvents {
	private StaffCradleEvents() {
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		if (event.getEntity() instanceof ServerPlayer player && player.containerMenu instanceof StaffCradleMenu menu
				&& menu.seatsStaffOf(player)) {
			menu.cradle().handBack();
		}
	}
}

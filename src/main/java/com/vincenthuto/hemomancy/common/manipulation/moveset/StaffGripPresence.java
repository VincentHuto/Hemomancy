package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncStaffGrip;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Tells other players how a player holds the Living Staff ({@link PacketSyncStaffGrip}), so an onlooker draws an idle
 * player in the right grip without reading that player's attachments. Sent to a player who starts tracking another,
 * and to every tracker when the grip changes. Verb presence also carries the grip while a verb is channelled.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class StaffGripPresence {
	private StaffGripPresence() {
	}

	@SubscribeEvent
	public static void onStartTracking(PlayerEvent.StartTracking event) {
		if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer watcher) {
			PacketHandler.sendToPlayer(watcher, of(target));
		}
	}

	/** Sends {@code player}'s grip to their trackers; call after the grip is set. */
	public static void changed(ServerPlayer player) {
		PacketHandler.sendTracking(player, of(player));
	}

	private static PacketSyncStaffGrip of(ServerPlayer player) {
		return new PacketSyncStaffGrip(player.getId(), Moveset.grip(player));
	}
}

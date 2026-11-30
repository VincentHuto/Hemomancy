package com.vincenthuto.hemomancy.client.network;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.ScarCarveClientData;
import com.vincenthuto.hemomancy.common.network.ClientPayloadHandlers;
import com.vincenthuto.hemomancy.common.network.scar.ScarCarveStatePacket;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The scar carve's client-bound payload (2026-11-29): the owner's open carve, sent on every change. */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class ClientboundScarCarveHandlers {
	private ClientboundScarCarveHandlers() {
	}

	@SubscribeEvent
	public static void register(FMLClientSetupEvent event) {
		ClientPayloadHandlers.register(ScarCarveStatePacket.TYPE, ClientboundScarCarveHandlers::handle);
	}

	static void handle(ScarCarveStatePacket packet, IPayloadContext context) {
		context.enqueueWork(() -> ScarCarveClientData.set(packet.open(), packet.scarId(), packet.layer(),
				packet.carvedLayers(), packet.opened(), packet.strays(), packet.yaw0(), packet.pitch0(), packet.consumedOffering()));
	}
}

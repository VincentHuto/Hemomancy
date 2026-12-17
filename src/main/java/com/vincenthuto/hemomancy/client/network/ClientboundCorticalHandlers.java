package com.vincenthuto.hemomancy.client.network;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.CorticalStormClientState;
import com.vincenthuto.hemomancy.client.render.world.cortical.CorticalStormLightning;
import com.vincenthuto.hemomancy.common.network.ClientPayloadHandlers;
import com.vincenthuto.hemomancy.common.network.cortical.CorticalStormStrikePacket;
import com.vincenthuto.hemomancy.common.network.cortical.PacketSyncCorticalStorm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The Cortical Storm's client-bound payloads (2026-12-08): where the storm stands, and a strike to stage. */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class ClientboundCorticalHandlers {
	private ClientboundCorticalHandlers() {
	}

	@SubscribeEvent
	public static void register(FMLClientSetupEvent event) {
		ClientPayloadHandlers.register(PacketSyncCorticalStorm.TYPE, ClientboundCorticalHandlers::anchor);
		ClientPayloadHandlers.register(CorticalStormStrikePacket.TYPE, ClientboundCorticalHandlers::strike);
	}

	static void anchor(PacketSyncCorticalStorm packet, IPayloadContext context) {
		CorticalStormClientState.setAnchor(packet.present(), packet.x(), packet.y(), packet.z(), packet.nodes(),
				packet.cables());
	}

	static void strike(CorticalStormStrikePacket packet, IPayloadContext context) {
		CorticalStormLightning.strike(packet.from(), packet.to().orElse(null), packet.seed());
	}
}

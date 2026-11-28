package com.vincenthuto.hemomancy.client.network;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.GravewalkClientState;
import com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeTally;
import com.vincenthuto.hemomancy.common.network.ClientPayloadHandlers;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.DeadPledgeSyncPacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.GravewalkPacket;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client halves of Mortem's moveset payloads (blood moveset, stage 3), registered with {@link ClientPayloadHandlers}. */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class ClientboundMortemHandlers {
	private ClientboundMortemHandlers() {
	}

	@SubscribeEvent
	public static void register(FMLClientSetupEvent event) {
		ClientPayloadHandlers.register(DeadPledgeSyncPacket.TYPE, ClientboundMortemHandlers::handle);
		ClientPayloadHandlers.register(GravewalkPacket.TYPE, ClientboundMortemHandlers::handle);
	}

	static void handle(DeadPledgeSyncPacket packet, IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			Minecraft minecraft = Minecraft.getInstance();
			DeadPledgeTally.mirror(packet, minecraft.level == null ? 0L : minecraft.level.getGameTime());
		});
	}

	static void handle(GravewalkPacket packet, IPayloadContext ctx) {
		ctx.enqueueWork(() -> GravewalkClientState.accept(packet));
	}
}

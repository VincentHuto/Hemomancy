package com.vincenthuto.hemomancy.common.capability.player.harbinger.scar;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.scars.PacketSyncScarsState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * The one way a Cerebral Scar becomes known: the scar is learned, any layers kept toward it are let go, the Vein-Mason's
 * first-scar lesson is recorded and the owner's scar state is resent. The Chamber carve calls it when its last layer
 * closes.
 */
public final class ScarLearning {
	private ScarLearning() {
	}

	public static void learn(ServerPlayer player, ResourceLocation scarId) {
		IScars scars = HemoCapabilityAccess.getScarState(player);
		scars.addKnownCerebralScar(scarId);
		scars.setCarvedLayers(scarId, 0);
		HarbingerAdvancementGranter.grantIfNotDone(player, HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_SCAR_LEARNED);
		PacketHandler.sendToPlayer(player, new PacketSyncScarsState(player, scars));
	}
}

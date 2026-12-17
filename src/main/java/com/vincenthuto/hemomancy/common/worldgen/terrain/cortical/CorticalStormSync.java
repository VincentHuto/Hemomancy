package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.worldgen.feature.CorticalArchipelagoFeature;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.cortical.PacketSyncCorticalStorm;
import com.vincenthuto.hemomancy.common.util.LastSent;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Tells each player where the Cortical Storm stands: every {@link CorticalStormRules#SYNC_INTERVAL} ticks (staggered
 * by entity id) an End player is sent the nearest Drift Mind within {@link CorticalStormRules#SYNC_RANGE}, or none, and
 * a player anywhere else is sent none. {@link LastSent} keeps it to changes, and already resends after a login, a
 * respawn or a change of dimension. What was last sent is session state, cleared through
 * {@code TransientServerStateEvents}.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class CorticalStormSync {
	private static final LastSent<PacketSyncCorticalStorm> SENT = new LastSent<>();

	private CorticalStormSync() {
	}

	@SubscribeEvent
	public static void onTick(LevelTickEvent.Post event) {
		if (!(event.getLevel() instanceof ServerLevel level)) {
			return;
		}
		long time = level.getGameTime();
		boolean inEnd = level.dimension() == Level.END;
		for (ServerPlayer player : level.players()) {
			if ((time + player.getId()) % CorticalStormRules.SYNC_INTERVAL != 0L) {
				continue;
			}
			PacketSyncCorticalStorm anchor = inEnd ? anchorFor(level, player) : PacketSyncCorticalStorm.none();
			if (SENT.changed(player, anchor)) {
				PacketHandler.sendToPlayer(player, anchor);
			}
		}
	}

	private static PacketSyncCorticalStorm anchorFor(ServerLevel level, ServerPlayer player) {
		int reach = CorticalStormRules.SYNC_RANGE;
		CorticalMinds.Mind mind = CorticalMinds.nearest(
				CorticalMinds.near(level, player.getBlockX(), player.getBlockZ(), reach), player.getX(), player.getZ(),
				reach);
		if (mind == null) {
			return PacketSyncCorticalStorm.none();
		}
		CorticalArchipelagoFeature.RegionPlan plan = CorticalArchipelagoFeature.plan(level, mind);
		List<CorticalArchipelagoPlan.Node> planned = plan.nodes();
		Map<CorticalArchipelagoPlan.Node, Integer> index = new IdentityHashMap<>();
		for (int i = 0; i < planned.size(); i++) {
			index.put(planned.get(i), i);
		}
		List<CorticalCloudBanks.Cable> cables = new ArrayList<>();
		for (CorticalArchipelagoFeature.Link link : plan.links()) {
			Integer from = index.get(link.from());
			Integer to = index.get(link.to());
			if (from != null && to != null) {
				cables.add(new CorticalCloudBanks.Cable(from, to));
			}
		}
		return new PacketSyncCorticalStorm(true, mind.x(), CorticalMinds.height(level, mind), mind.z(),
				CorticalCloudBanks.nodesOf(planned), cables);
	}

	public static void forget(Player player) {
		SENT.forget(player);
	}

	public static void clearSessionState() {
		SENT.clear();
	}
}

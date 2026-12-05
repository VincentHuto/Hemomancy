package com.vincenthuto.hemomancy.common.item.harbinger.tool;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncCrasisGlance;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Who has their Crasis Gauge raised, kept for watchers (2026-12-03): each raise and lower goes to the player's trackers
 * ({@link PacketSyncCrasisGlance}), and a tracker who starts seeing a player is told. The glance itself is the
 * wearer's client's; this is session state only, cleared through {@code TransientServerStateEvents}.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class CrasisGlancePresence {
	private static final Set<UUID> RAISED = new HashSet<>();

	private CrasisGlancePresence() {
	}

	/** Records a raise or lower and tells watchers. A raise without a worn gauge is refused; returns whether taken. */
	public static boolean raise(ServerPlayer player, boolean raised) {
		if (raised && !CrasisGauges.worn(player)) return false;
		boolean changed = raised ? RAISED.add(player.getUUID()) : RAISED.remove(player.getUUID());
		if (changed) PacketHandler.sendToTrackers(player, packetFor(player));
		return true;
	}

	public static boolean raised(Player player) {
		return RAISED.contains(player.getUUID());
	}

	public static PacketSyncCrasisGlance packetFor(ServerPlayer player) {
		return new PacketSyncCrasisGlance(player.getId(), raised(player));
	}

	/** A watcher who starts seeing a player is told the wrist's state either way, so no stale raise outlives a gap. */
	@SubscribeEvent
	public static void onStartTracking(PlayerEvent.StartTracking event) {
		if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer watcher
				&& (raised(target) || CrasisGauges.worn(target))) {
			PacketHandler.sendToPlayer(watcher, packetFor(target));
		}
	}

	/** Death drops the wrist; the client's own lower may come too late, from a player no longer alive. */
	@SubscribeEvent
	public static void onDeath(LivingDeathEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) raise(player, false);
	}

	@SubscribeEvent
	public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) raise(player, false);
	}

	@SubscribeEvent
	public static void onGameModeChange(PlayerEvent.PlayerChangeGameModeEvent event) {
		if (event.getEntity() instanceof ServerPlayer player
				&& event.getNewGameMode() == net.minecraft.world.level.GameType.SPECTATOR) raise(player, false);
	}

	public static void logout(ServerPlayer player) {
		RAISED.remove(player.getUUID());
	}

	public static void clearSessionState() {
		RAISED.clear();
	}
}

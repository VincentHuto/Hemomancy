package com.vincenthuto.hemomancy.common.manipulation;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemoryEntryKind;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationUpkeep;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedAccessRules;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class ManipulationChannelManager {
	private static final int PULSE_TICKS = 20;
	private static final int MASTERY_TICKS = 100;
	private static final Map<UUID, ChannelState> CHANNELS = new ConcurrentHashMap<>();

	private ManipulationChannelManager() {
	}

	/** Starts the selected continuous manipulation's channel, as R does for the selection. */
	public static void start(ServerPlayer player) {
		start(player, selectedContinuous(player));
	}

	/** Starts {@code manipulation}'s channel: from R's cast of the selection, or another caller's named memory. */
	public static void start(ServerPlayer player, BloodManipulation manipulation) {
		if (CHANNELS.containsKey(player.getUUID()) || com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis.blocksActions(player)) return;
		if (manipulation == null || !channelable(player, manipulation) || !player.isAlive() || manipulation.isOnCooldown(player)) return;
		if (!manipulation.canContinueChannel(player, player.level())) return;
		if (manipulation.tryPerformContinuousPulse(player, player.level(), player.getMainHandItem(),
				player.blockPosition())) {
			long now = player.level().getGameTime();
			CHANNELS.put(player.getUUID(), new ChannelState(manipulation.getName(), now, now));
            com.vincenthuto.hemomancy.common.manipulation.animation.CastingAnimationManager.channelStart(player, manipulation);
			ManipulationCastSounds.play(player.level(), player, manipulation);
			ManipulationParticles.activate(player, manipulation);
		}
	}

	public static void stop(ServerPlayer player) {
		stop(player, true);
	}

	public static void stop(ServerPlayer player, boolean released) {
		ChannelState state = CHANNELS.remove(player.getUUID());
		if (state == null) return;
        com.vincenthuto.hemomancy.common.manipulation.animation.CastingAnimationManager.channelStop(player, released);
		ManipulationVisuals.endChannel(player, state.manipulationName());
		BloodManipulation manipulation = ManipulationInit.getByName(state.manipulationName());
		if (manipulation != null) manipulation.finishContinuousAction(player, released);
	}

	public static boolean isChanneling(UUID playerId) {
		return CHANNELS.containsKey(playerId);
	}

	public static void clearSessionState() {
		for (Map.Entry<UUID, ChannelState> entry : CHANNELS.entrySet()) {
			BloodManipulation manipulation = ManipulationInit.getByName(entry.getValue().manipulationName());
			if (manipulation != null) manipulation.clearContinuousSession(entry.getKey());
		}
		CHANNELS.clear();
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		ChannelState state = CHANNELS.get(player.getUUID());
		if (state == null) return;
		if (!player.isAlive() || com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis.blocksActions(player)) {
			stop(player, false);
			return;
		}
		BloodManipulation manipulation = ManipulationInit.getByName(state.manipulationName());
		if (manipulation == null || !channelable(player, manipulation)
				|| !manipulation.canContinueChannel(player, player.level())) {
			stop(player, false);
			return;
		}
		manipulation.tickContinuousAction(player, player.level());
		if (!CHANNELS.containsKey(player.getUUID())) return;
		long now = player.level().getGameTime();
		if (now - state.lastPulseTick() < PULSE_TICKS) return;
		if (!manipulation.tryPerformContinuousPulse(player, player.level(), player.getMainHandItem(),
				player.blockPosition())) {
			stop(player, false);
			return;
		}
		long lastMasteryTick = state.lastMasteryTick();
		if (now - lastMasteryTick >= MASTERY_TICKS) {
			manipulation.recordSuccessfulUse(player);
			lastMasteryTick = now;
		}
		CHANNELS.put(player.getUUID(), new ChannelState(state.manipulationName(), now, lastMasteryTick));
	}

	/** Called by {@code TransientServerStateEvents} when the player logs out. */
	public static void logout(ServerPlayer player) {
		stop(player, false);
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) stop(player, false);
	}

	@SubscribeEvent
	public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) stop(player, false);
	}

	private static BloodManipulation selectedContinuous(ServerPlayer player) {
		if (UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player))) return null;
		var known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null || known.getSelectedMemoryRef().kind() != MemoryEntryKind.MANIPULATION
				|| known.getSelectedManip() == null) return null;
		BloodManipulation selected = ManipulationInit.getByName(known.getSelectedManip().getName());
		if (selected == null || selected.getType() != EnumManipulationType.CONTINUOUS
				|| !known.isManipEquipped(selected)) return null;
		return selected;
	}

	/**
	 * Whether {@code manipulation} may channel now: blood powers are not locked, it is continuous and equipped, and it
	 * is pinned to an auxiliary key or is the selection. A pin cleared mid-channel ends it.
	 */
	private static boolean channelable(ServerPlayer player, BloodManipulation manipulation) {
		if (UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player))) return false;
		var known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null || manipulation.getType() != EnumManipulationType.CONTINUOUS || !known.isManipEquipped(manipulation)) return false;
		return known.getSelectedMemoryRef().kind() == MemoryEntryKind.MANIPULATION && known.getSelectedManip() != null
				&& manipulation.getName().equals(known.getSelectedManip().getName());
	}

	private record ChannelState(String manipulationName, long lastPulseTick, long lastMasteryTick) {
	}
}

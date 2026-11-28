package com.vincenthuto.hemomancy.common.manipulation.ferric;

import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Ferric moveset's gesture cooldowns that are not a registered R cooldown (blood moveset, stage 3): the flick, the
 * needle family's burst and fan, the quick-release pillar and Recoil's own. A session map keyed by player, each gesture
 * by its own name, cleared through {@code TransientServerStateEvents}; a relog forgives them. Server only.
 */
public final class FerricCooldowns {
	public static final String FLICK = "flick", BURST = "burst", PILLAR = "pillar", RECOIL = "recoil";

	/** Player to gesture to the game time it is ready again. */
	private static final Map<UUID, Map<String, Long>> COOLDOWNS = new HashMap<>();

	private FerricCooldowns() {
	}

	/** Whether {@code gesture} is ready for {@code player} now. */
	public static boolean ready(Player player, String gesture) {
		return readyIn(player, gesture) <= 0;
	}

	/** Ticks until {@code gesture} is ready again for {@code player}; 0 when it is. */
	public static int readyIn(Player player, String gesture) {
		Map<String, Long> mine = COOLDOWNS.get(player.getUUID());
		Long ready = mine == null ? null : mine.get(gesture);
		if (ready == null) return 0;
		return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, ready - player.level().getGameTime()));
	}

	/** Starts {@code gesture}'s cooldown of {@code ticks} for {@code player}. */
	public static void start(Player player, String gesture, int ticks) {
		COOLDOWNS.computeIfAbsent(player.getUUID(), id -> new HashMap<>())
				.put(gesture, player.level().getGameTime() + Math.max(0, ticks));
	}

	public static void clearSessionState() {
		COOLDOWNS.clear();
	}

	public static void logout(Player player) {
		COOLDOWNS.remove(player.getUUID());
	}
}

package com.vincenthuto.hemomancy.common.manipulation.moveset;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player server work a moveset move started that keeps running whatever the key or the use button does next
 * (blood moveset, stage 3): a run carried on after the press, a jet that burns out after it, bodies still being reeled
 * after the heavy is let go, a walk under the ground that finishes on its own. A school starts one with
 * {@link #start}, under a name of its own, and it is ticked once a server tick from {@code MoveService.tick} (the
 * player's tick) until it says it is done, it is replaced or stopped, or the player dies, logs out, respawns or changes
 * dimension. Each end is told to the ticker once, with why ({@link Ticker#end}).
 *
 * <p>This is not a hold: the key's hold is {@link MoveStrike#tick}, which ends when the key comes up. Names no
 * manipulation. Session state, cleared through {@code TransientServerStateEvents}.
 */
public final class MovesetTicks {
	/** Why a ticker stopped. */
	public enum End {
		/** It returned false: its work is done. */
		DONE,
		/** {@link #stop}, or a new ticker started under the same name. */
		STOPPED,
		/** The player died. */
		DEATH,
		/** The player respawned or changed dimension. */
		MOVED,
		/** The player logged out: nothing may be sent to them. */
		LOGOUT
	}

	/** The work. */
	@FunctionalInterface
	public interface Ticker {
		/** One server tick; false when the work is done. */
		boolean tick(ServerPlayer player);

		/** Once, when the ticker stops for any reason. */
		default void end(ServerPlayer player, End why) {
		}
	}

	private static final Map<UUID, Map<String, Ticker>> RUNNING = new HashMap<>();

	private MovesetTicks() {
	}

	/**
	 * Starts {@code ticker} for {@code player} under {@code name} (a school's own name, such as {@code "animus.heave"}).
	 * A ticker already running under that name is ended first ({@link End#STOPPED}). The first tick comes on the
	 * player's next tick.
	 */
	public static void start(ServerPlayer player, String name, Ticker ticker) {
		if (player == null || name == null || ticker == null) return;
		Ticker before = RUNNING.computeIfAbsent(player.getUUID(), id -> new LinkedHashMap<>()).put(name, ticker);
		if (before != null && before != ticker) before.end(player, End.STOPPED);
	}

	/** Whether a ticker runs for {@code player} under {@code name}. */
	public static boolean running(Player player, String name) {
		Map<String, Ticker> mine = player == null ? null : RUNNING.get(player.getUUID());
		return mine != null && mine.containsKey(name);
	}

	/** Stops the ticker running under {@code name}, if any ({@link End#STOPPED}). */
	public static void stop(ServerPlayer player, String name) {
		Map<String, Ticker> mine = RUNNING.get(player.getUUID());
		if (mine == null) return;
		Ticker ticker = mine.remove(name);
		if (mine.isEmpty()) RUNNING.remove(player.getUUID());
		if (ticker != null) ticker.end(player, End.STOPPED);
	}

	/**
	 * One server tick of every ticker {@code player} has, in the order they were started. A dead player's tickers end
	 * ({@link End#DEATH}) instead. Called from {@code MoveService.tick}.
	 */
	static void tick(ServerPlayer player) {
		Map<String, Ticker> mine = RUNNING.get(player.getUUID());
		if (mine == null) return;
		if (!player.isAlive()) {
			endAll(player, End.DEATH);
			return;
		}
		for (Map.Entry<String, Ticker> entry : new ArrayList<>(mine.entrySet())) {
			// A ticker may have been stopped or replaced by one that ran before it this tick.
			if (mine.get(entry.getKey()) != entry.getValue()) continue;
			if (!entry.getValue().tick(player) && mine.remove(entry.getKey(), entry.getValue())) {
				entry.getValue().end(player, End.DONE);
			}
		}
		if (mine.isEmpty()) RUNNING.remove(player.getUUID(), mine);
	}

	/** The player respawned or changed dimension: every ticker ends ({@link End#MOVED}). */
	public static void moved(ServerPlayer player) {
		endAll(player, End.MOVED);
	}

	private static void endAll(ServerPlayer player, End why) {
		Map<String, Ticker> mine = RUNNING.remove(player.getUUID());
		if (mine == null) return;
		for (Ticker ticker : List.copyOf(mine.values())) ticker.end(player, why);
	}

	/** The server's session state is cleared (it is stopping): every ticker is forgotten without being told. */
	public static void clearSessionState() {
		RUNNING.clear();
	}

	/** Called by {@code TransientServerStateEvents} when the player logs out: each ticker ends ({@link End#LOGOUT}). */
	public static void logout(Player player) {
		if (player instanceof ServerPlayer server) endAll(server, End.LOGOUT);
		else RUNNING.remove(player.getUUID());
	}
}

package com.vincenthuto.hemomancy.common.item.weaponart;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

/**
 * Each wielder's weapon-art state for this server session: the move playing, the last link of the chain, a queued press,
 * a hold in progress and a change of state in progress. Cleared through {@code TransientServerStateEvents}.
 */
public final class WeaponArtSessions {
	private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

	private WeaponArtSessions() {
	}

	static Session of(ServerPlayer player) {
		Session session = SESSIONS.computeIfAbsent(player.getUUID(), id -> new Session());
		session.player = player;
		return session;
	}

	static Session peek(UUID id) {
		return SESSIONS.get(id);
	}

	static Iterable<Session> all() {
		return SESSIONS.values();
	}

	public static void clearSessionState() {
		SESSIONS.clear();
	}

	public static void logout(ServerPlayer player) {
		Session session = SESSIONS.remove(player.getUUID());
		if (session != null) WeaponArtService.release(session);
	}

	static final class Session {
		ServerPlayer player;
		/** The move playing, or null when idle. */
		WeaponMove move;
		Item item;
		int slot;
		net.minecraft.world.level.Level level;
		int link = -1;
		boolean light;
		long start;
		float charge = 1;
		float startYaw;
		final IntSet hit = new IntOpenHashSet();
		/** Whether this move has hurt a body yet: its once-a-move extras go with the first body it hurts. */
		boolean landed;
		boolean queued;
		/** The chain so far: the last light link that finished, when, and as which move. */
		int lastLink = -1;
		long lastEnd = Long.MIN_VALUE / 2;
		WeaponMove lastLight;
		/** A hold begun with use: whether it is the channel, and whether the channel already fired. */
		boolean holding;
		boolean channel;
		boolean channelFired;
		long switchingUntil = Long.MIN_VALUE / 2;
		boolean slowed;
	}
}

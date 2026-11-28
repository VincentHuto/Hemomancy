package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.util.ClientBridge;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which slot a weapon-grip right-click hold is running: {@code HEAVY} for a plain hold, {@code GUARD} for a sneaking
 * one. Begun by {@code LivingStaffItem.use} on both sides, ended when the use stops. Each side keeps its own map, since
 * a single-player world runs both in one process. An onlooker's held slot is what their server last sent.
 *
 * <p>The server also keeps what answered the hold when it began ({@link #answers}): when that changes under a running
 * hold (the active family changed, a weapon form was taken) the hold ends cleanly and the new answer waits for the next
 * press. The server's maps are session state, cleared through {@code TransientServerStateEvents}.
 *
 * <p>Each side also keeps the game tick a hold began, so {@link #quickRelease} can say, for every family alike, whether
 * a hold let go now was a quick release ({@link MovesetTuning#quickRelease}). The Staff ends a Sculpting's session
 * before it ends the hold, so a Sculpting's {@code end} can still ask.
 */
public final class MovesetHolds {
	private static final Map<UUID, MovesetSlot> SERVER = new ConcurrentHashMap<>();
	private static final Map<UUID, MovesetSlot> CLIENT = new ConcurrentHashMap<>();
	/** What answered each running server hold when it began; {@link #PLAIN} for plain blood's guard or nothing. */
	private static final Map<UUID, Object> ANSWERED = new ConcurrentHashMap<>();
	/** The game tick each running hold began, per side. */
	private static final Map<UUID, Long> BEGUN_SERVER = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> BEGUN_CLIENT = new ConcurrentHashMap<>();
	private static final Object PLAIN = new Object();
	/** Server holds whose guard move stood down: the plain block answers the rest of that hold. */
	private static final Set<UUID> STOOD_DOWN = ConcurrentHashMap.newKeySet();

	private MovesetHolds() {
	}

	/** The slot the player's hold runs; {@code HEAVY} when none is recorded or nothing is being used. */
	public static MovesetSlot held(Player player) {
		if (player.level().isClientSide) {
			Optional<MovesetSlot> sent = ClientBridge.get().onlookerHeldSlot(player);
			if (sent.isPresent()) return sent.get();
		}
		if (!player.isUsingItem()) return MovesetSlot.HEAVY;
		return side(player).getOrDefault(player.getUUID(), MovesetSlot.HEAVY);
	}

	/** Whether a weapon-grip hold is running for the player on this side: one was begun and the use goes on. */
	public static boolean holding(Player player) {
		return player.isUsingItem() && side(player).containsKey(player.getUUID());
	}

	/** The slot a hold was begun in on this side, whether or not the use is running yet. */
	public static Optional<MovesetSlot> begun(Player player) {
		return Optional.ofNullable(side(player).get(player.getUUID()));
	}

	public static void begin(Player player, MovesetSlot slot) {
		side(player).put(player.getUUID(), slot);
		startedAt(player.level().isClientSide).put(player.getUUID(), player.level().getGameTime());
		if (!player.level().isClientSide) forgetAnswer(player);
	}

	public static void end(Player player) {
		side(player).remove(player.getUUID());
		startedAt(player.level().isClientSide).remove(player.getUUID());
		if (!player.level().isClientSide) forgetAnswer(player);
	}

	/** Ticks since the player's hold began on this side, or -1 with none begun. */
	public static int heldTicks(Player player) {
		Long began = startedAt(player.level().isClientSide).get(player.getUUID());
		if (began == null) return -1;
		return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, player.level().getGameTime() - began));
	}

	/**
	 * Whether the player's hold, let go now, is a quick release: begun fewer than {@link MovesetTuning#quickReleaseTicks}
	 * ticks ago. False with no hold begun. Every family with a quick-release gesture asks this (or, counting its own
	 * ticks, {@link MovesetTuning#quickRelease}), so the window is the same for all.
	 */
	public static boolean quickRelease(Player player) {
		return MovesetTuning.quickRelease(heldTicks(player));
	}

	/**
	 * Server: whether {@code answer} (the held move's Sculpting, or null for plain blood) is still what answered this
	 * hold when it began. The first call of a hold records it and says yes; a later call with anything else says no.
	 */
	public static boolean answers(Player player, Object answer) {
		Object now = answer == null ? PLAIN : answer;
		return ANSWERED.computeIfAbsent(player.getUUID(), id -> now) == now;
	}

	/**
	 * Server: the guard move running this hold stands down for the rest of it (blood moveset, stage 3), so the plain
	 * block stands in for the same hold ({@code GuardService.standIn}) until the use stops, whatever the move would claim.
	 * For a guard move whose design hands the hold to the plain block when a pulse goes unpaid (from its
	 * {@code VerbSculpting.refused}). Does nothing without a running server hold.
	 */
	public static void standDown(Player player) {
		if (player == null || player.level().isClientSide || !SERVER.containsKey(player.getUUID())) return;
		STOOD_DOWN.add(player.getUUID());
	}

	/** Server: whether the guard move of the running hold stood down ({@link #standDown}). */
	public static boolean stoodDown(Player player) {
		return player != null && !player.level().isClientSide && STOOD_DOWN.contains(player.getUUID());
	}

	private static void forgetAnswer(Player player) {
		ANSWERED.remove(player.getUUID());
		STOOD_DOWN.remove(player.getUUID());
	}

	private static Map<UUID, MovesetSlot> side(Player player) {
		return player.level().isClientSide ? CLIENT : SERVER;
	}

	private static Map<UUID, Long> startedAt(boolean client) {
		return client ? BEGUN_CLIENT : BEGUN_SERVER;
	}

	public static void clearSessionState() {
		SERVER.clear();
		ANSWERED.clear();
		BEGUN_SERVER.clear();
		STOOD_DOWN.clear();
	}

	public static void logout(Player player) {
		SERVER.remove(player.getUUID());
		forgetAnswer(player);
		BEGUN_SERVER.remove(player.getUUID());
	}

	/** The client forgets its holds when it leaves a world. */
	public static void clearClient() {
		CLIENT.clear();
		BEGUN_CLIENT.clear();
	}
}

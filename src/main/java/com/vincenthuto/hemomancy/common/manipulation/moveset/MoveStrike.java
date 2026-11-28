package com.vincenthuto.hemomancy.common.manipulation.moveset;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * A school's movement move (blood moveset, stage 3): what the movement key does in place of plain blood's rush, latch,
 * or both. {@code MoveService} asks it before plain blood on every press and at the latch; a part it does not take stays
 * plain, so a school that replaces only the press still clings and throws the tendon. Carried by its owner's
 * {@link MovesetKit} ({@code move}) and found through {@link Moveset#move}. One instance serves every player: per-player
 * state lives in the school's own session maps.
 *
 * <p>The server decides. The owner's client may guess the press ({@link #predictPress}) and a taken hold
 * ({@link #predictHold}) and carry its own body each tick after ({@link #predictTick}); a press or latch the client
 * guessed as the school's that the server then refuses, or a move the server ends while the client carries it
 * ({@link MoveService#stopGuess}), comes back as one {@code MovePressDeclinedPacket}, which ends the guess
 * ({@link #declined}). Motion the server makes reaches the owner through
 * {@link MoveService#push}. Work that must outlive the key (a run carried after the press, bodies reeled after the
 * release) runs as a {@link MovesetTicks} ticker, not from {@link #tick}.
 */
public interface MoveStrike {
	/** What the owner's client did with a press, sent with it. */
	enum Prediction {
		/** Nothing moved: the server's answer, whichever it is, sends its motion. */
		NONE,
		/** The client moved the body as plain blood's rush (or leap). */
		PLAIN,
		/** The client moved the body as this school move. */
		SCHOOL;

		public static Prediction byId(int id) {
			return id >= 0 && id < values().length ? values()[id] : NONE;
		}
	}

	/**
	 * Server: the key went down, with the player's walking input as {@code direction}. Pays through its own owner.
	 * {@code predicted} is true when the owner's client already moved the body as this move ({@link Prediction#SCHOOL}),
	 * so the server sends motion only where its own result differs; false means it must send its motion. False back
	 * means "not mine now": plain blood's rush answers the same press.
	 */
	boolean press(ServerPlayer player, Vec3 direction, boolean predicted);

	/**
	 * Server: the key is still held at the latch delay. True takes the hold, which then gets {@link #tick} until
	 * {@link #release}; false lets plain blood's latch (a cling or a tendon) answer. {@link MoveService#plainLatch} says
	 * what that latch would take.
	 */
	boolean hold(ServerPlayer player);

	/**
	 * Server, each tick of a hold this move took, before {@link #tick}: true hands the key back to plain blood. The hold
	 * is released ({@link #release}) and plain blood's latch runs the same tick, so a hold that meets a wall clings.
	 */
	default boolean yields(ServerPlayer player) {
		return false;
	}

	/** Server: one tick of a hold this move took, while the key stays down. */
	default void tick(ServerPlayer player) {
	}

	/** Server: the key came up, or the hold was ended (the family changed, the focus left the hand, a yield, death). */
	default void release(ServerPlayer player) {
	}

	/**
	 * Server: ticks until this move would take a press again, sent to the owner when a press their client guessed as
	 * this move is refused, so its own cooldown mirror can be stamped. 0 when it keeps none.
	 */
	default int readyIn(ServerPlayer player) {
		return 0;
	}

	/**
	 * The owner's client, on the press: whether it moves the body itself now. {@link Prediction#SCHOOL}: it has begun this
	 * move's motion and {@link #predictTick} carries it on; {@link Prediction#PLAIN}: the press is plain blood's, and the
	 * client guesses the rush as it would with no school move; {@link Prediction#NONE}: it guesses nothing and waits for
	 * the server. The default guesses nothing.
	 */
	default Prediction predictPress(Player player, Vec3 direction) {
		return Prediction.NONE;
	}

	/**
	 * The owner's client, at the latch (the key still held after the latch delay), when no guess from the press is
	 * running: true when it begins this move's held motion itself, which {@link #predictTick} then carries.
	 */
	default boolean predictHold(Player player) {
		return false;
	}

	/**
	 * The owner's client, each tick after a press it claimed ({@link Prediction#SCHOOL}) or a hold it took
	 * ({@link #predictHold}): one tick of the guessed motion. {@code ticks} counts from 1, the tick after the press or the
	 * latch; {@code held} says the key is still down. False ends the guess (the move is over, or the server never
	 * answered as expected); it also ends when this move stops answering the key or a refusal arrives.
	 */
	default boolean predictTick(Player player, int ticks, boolean held) {
		return false;
	}

	/**
	 * The owner's client: the server refused a press or latch this client guessed as this move, or ended the move the
	 * client was carrying ({@link MoveService#stopGuess}). Stop the guessed motion and restamp any cooldown mirror from
	 * {@code readyInTicks} ({@link #readyIn}); after a refused press the server's plain rush follows.
	 */
	default void declined(Player player, int readyInTicks) {
	}

	/**
	 * Both sides, each tick, for the HUD (the owner's decision, 2026-11-27): whether a press (or, for a move that takes only
	 * the hold, a hold) would be this move's now, read by the same rule {@link #press} and {@link #predictPress} use (a
	 * client its mirrors, the server its records), with the walking input the player holds now; otherwise why plain blood
	 * answers instead. Changes nothing. The default always answers.
	 */
	default MoveReadiness readiness(Player player) {
		return MoveReadiness.READY;
	}

	/**
	 * Whether this move takes the press at all. False for a move that takes only the hold: its press is plain blood's by
	 * design, never a fallback, so no fallback line is said for it.
	 */
	default boolean takesPress() {
		return true;
	}
}

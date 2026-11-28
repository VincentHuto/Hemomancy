package com.vincenthuto.hemomancy.common.manipulation.ductilis;

/**
 * The Stare's numbers (blood moveset, stage 3: Deadly Gaze as a heavy family of one), free of Minecraft types. The hold
 * charges the gaze over {@link #CHARGE_TICKS}; from half charge the first body on its line is stared down, its
 * navigation stopped and kept Disrupted, for a capped time (Paralysis's caps), after which that body cannot be stared
 * again for a while. Released at half charge or more the gaze is cast at that charge (its own cast slams at full charge).
 */
public final class DeadlyGazeStareRules {
	/** Ticks to full charge: the R cast's own. */
	public static final int CHARGE_TICKS = 40;
	/** The charge from which a body is stared down, and from which a release casts the gaze. */
	public static final double STARE_FROM = 0.5D;
	/** The gaze's line: its base length and what full charge adds. */
	public static final double BASE_RANGE = 12.0D, RANGE_PER_CHARGE = 20.0D;
	/** How long one stare stalls a mob and a player, then how long that body is spared another. */
	public static final int MOB_STALL_TICKS = 60, PLAYER_STALL_TICKS = 20, RESTARE_WAIT_TICKS = 40;
	/** Ticks between the hold's pulses, and what a pulse that stares a body costs before the cost ledger. */
	public static final int CADENCE = 10;
	public static final double STARE_ML = 5.0D;
	/** How long each staring pulse leaves the body Disrupted: to the next pulse and a little over. */
	public static final int DISRUPTED_TICKS = 12;

	private DeadlyGazeStareRules() {
	}

	/** The charge, 0 to 1, of a hold {@code heldTicks} old. */
	public static double charge(long heldTicks) {
		return Math.max(0.0D, Math.min(1.0D, heldTicks / (double) CHARGE_TICKS));
	}

	/** How far the gaze reaches at {@code charge}. */
	public static double range(double charge) {
		return BASE_RANGE + RANGE_PER_CHARGE * Math.max(0.0D, Math.min(1.0D, charge));
	}

	/** Whether the gaze stares a body down at {@code charge}. */
	public static boolean stares(double charge) {
		return charge >= STARE_FROM;
	}

	/** How long one stare stalls a body: shorter on a player. */
	public static int stallTicks(boolean player) {
		return player ? PLAYER_STALL_TICKS : MOB_STALL_TICKS;
	}

	/** Whether a body spared until {@code sparedUntil} (negative: never stared) may be stared at {@code now}. */
	public static boolean mayStare(long sparedUntil, long now) {
		return sparedUntil < 0L || now >= sparedUntil;
	}

	/** When a body first stared at {@code stalledAt} is spared until: its stall, then the wait. */
	public static long sparedUntil(long stalledAt, boolean player) {
		return stalledAt + stallTicks(player) + RESTARE_WAIT_TICKS;
	}

	/** Whether a stare begun at {@code stalledAt} still stalls at {@code now}. */
	public static boolean stalls(long stalledAt, long now, boolean player) {
		return stalledAt >= 0L && now - stalledAt < stallTicks(player);
	}

	/** Whether a release at {@code charge} casts the gaze; below half it fizzles before any payment. */
	public static boolean casts(double charge) {
		return charge >= STARE_FROM;
	}
}

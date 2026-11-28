package com.vincenthuto.hemomancy.common.manipulation.moveset;

import net.minecraft.world.phys.Vec3;

/**
 * Pure rules for the plain blood guard (blood moveset, stage 1): which hits it meets, what it takes off and what that
 * costs, when its upkeep falls due, and the shield's presentation timeline. The tunable numbers come in as arguments
 * from {@link MovesetTuning}; the constants here are the timeline and the guard's own lockout.
 */
public final class GuardRules {
	/** Ticks the shield takes to harden onto the forearm once the guard is up. */
	public static final int RAISE_TICKS = 3;
	/** Ticks a blocked hit flexes the shield back and flashes across its face. */
	public static final int STRUCK_TICKS = 6;
	/** Ticks the shield frays off the arm once the guard is lowered. */
	public static final int LOWER_TICKS = 5;
	/** A guard that ran dry cannot be raised again for this long, so a held button does not re-raise it every press. */
	public static final int DROP_LOCKOUT_TICKS = 10;

	private GuardRules() {
	}

	/**
	 * Whether a hit coming from {@code toAttacker} lies within {@code arcDegrees} either side of {@code look}, measured
	 * on the ground plane. A hit from straight above or below, or a look straight up or down, counts as frontal.
	 */
	public static boolean inArc(Vec3 look, Vec3 toAttacker, double arcDegrees) {
		double lookLength = Math.sqrt(look.x * look.x + look.z * look.z);
		double towardLength = Math.sqrt(toAttacker.x * toAttacker.x + toAttacker.z * toAttacker.z);
		if (lookLength < 1.0E-6D || towardLength < 1.0E-6D) return true;
		double cos = (look.x * toAttacker.x + look.z * toAttacker.z) / (lookLength * towardLength);
		double degrees = Math.toDegrees(Math.acos(Math.max(-1.0D, Math.min(1.0D, cos))));
		return degrees <= arcDegrees;
	}

	/** The points the guard takes off a hit of {@code amount}. */
	public static float blocked(float amount, double blockShare) {
		if (amount <= 0.0F) return 0.0F;
		return (float) (amount * Math.max(0.0D, Math.min(1.0D, blockShare)));
	}

	/**
	 * The points a paid block takes off: {@code blocked} at full work, less when a dry owner's pulse paid it
	 * ({@code workScale} under 1). Never more than was blocked, never below nothing.
	 */
	public static float taken(float blocked, double workScale) {
		if (blocked <= 0.0F) return 0.0F;
		return (float) (blocked * Math.max(0.0D, Math.min(1.0D, workScale)));
	}

	/** The blood {@code blockedPoints} cost. */
	public static double price(float blockedPoints, double mlPerPoint) {
		return Math.max(0.0F, blockedPoints) * mlPerPoint;
	}

	/** The guard meets only a direct hit or a projectile, and never an explosion, a fall or a bypassing source. */
	public static boolean blockable(boolean hasDirectEntity, boolean excludedSource) {
		return hasDirectEntity && !excludedSource;
	}

	/** Whether the upkeep falls due on the {@code heldTicks}-th tick held; the first second is paid at the raise. */
	public static boolean upkeepDue(int heldTicks, int ticksPerSecond) {
		return heldTicks > 0 && heldTicks % Math.max(1, ticksPerSecond) == 0;
	}

	/** How far the shield has hardened, 0 to 1, {@code ticksUp} ticks after the guard went up. */
	public static float raise(double ticksUp) {
		return (float) Math.max(0.0D, Math.min(1.0D, ticksUp / RAISE_TICKS));
	}

	/** The struck flex, 0 to 1 and back, {@code ticksSinceHit} ticks after a hit; 0 outside the flex. */
	public static float struck(double ticksSinceHit) {
		if (ticksSinceHit < 0.0D || ticksSinceHit > STRUCK_TICKS) return 0.0F;
		return (float) Math.sin(Math.PI * ticksSinceHit / STRUCK_TICKS);
	}

	/** How much shield is left, 1 to 0, {@code ticksDown} ticks after the guard was lowered. */
	public static float lowering(double ticksDown) {
		return (float) Math.max(0.0D, Math.min(1.0D, 1.0D - ticksDown / LOWER_TICKS));
	}
}

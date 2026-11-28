package com.vincenthuto.hemomancy.common.manipulation.moveset;

/**
 * Every number the moveset's own moves use, first values for hand tuning. The tuning client pushes a file's values in
 * through {@link #set}; everything else reads {@link #get}. Shared by both sides of a single-player world.
 *
 * @param guardBlockShare        the share of a frontal hit the plain block takes off
 * @param guardMlPerPoint        blood paid for each point blocked
 * @param guardUpkeepMlPerSecond blood paid each second the guard is held
 * @param guardArcDegrees        how far either side of the look a hit still counts as frontal
 * @param guardPace              walking pace while guarding, from 0 to 1
 * @param rushMl                 blood a rush costs, through Blood Rush
 * @param rushCooldownTicks      ticks before the next rush
 * @param rushImpulse            the rush's push
 * @param latchDelayTicks        how long the movement key must still be held before it latches a cling or a tendon
 * @param rushOnPress            true: the rush goes on the press; false: only a short tap rushes
 * @param tendonFloorClearance   an upward face no higher than this above the feet is floor the player could run on,
 *                               which the tendon never takes (the owner's ruling of 2026-11-25)
 * @param quickReleaseTicks      a heavy let go in fewer ticks than this is a quick release, for every family with a
 *                               quick-release gesture (stage 3); read through {@link #quickRelease}
 */
public record MovesetTuning(double guardBlockShare, double guardMlPerPoint, double guardUpkeepMlPerSecond,
		double guardArcDegrees, double guardPace, double rushMl, int rushCooldownTicks, double rushImpulse,
		int latchDelayTicks, boolean rushOnPress, double tendonFloorClearance, int quickReleaseTicks) {
	public static final MovesetTuning DEFAULT =
			new MovesetTuning(0.5, 4.0, 2.0, 100.0, 0.5, 25.0, 20, 0.9, 5, true, 0.6, 6);

	private static volatile MovesetTuning current = DEFAULT;

	public static MovesetTuning get() {
		return current;
	}

	/**
	 * Whether a heavy held {@code heldTicks} (counted from the press) and let go is a quick release: the one window
	 * every family's quick-release gesture answers to. {@code MovesetHolds.quickRelease} asks it for a running hold.
	 */
	public boolean releasedQuickly(int heldTicks) {
		return heldTicks >= 0 && heldTicks < Math.max(1, quickReleaseTicks);
	}

	/** {@link #releasedQuickly} on the tuning now. */
	public static boolean quickRelease(int heldTicks) {
		return get().releasedQuickly(heldTicks);
	}

	/** Replaces the tuning; null restores {@link #DEFAULT}. */
	public static void set(MovesetTuning tuning) {
		current = tuning == null ? DEFAULT : tuning;
	}
}

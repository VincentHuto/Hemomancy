package com.vincenthuto.hemomancy.common.manipulation.animus;

/**
 * The Blood Shot family's heavy in the Staff's weapon grip (blood moveset, stage 1), as plain numbers: a held right
 * click charges and the release fires. A quick release fires the shot (Guided once that form is unlocked); a release
 * at full charge lobs the Hematic Mortar once that form is unlocked. Each form then casts through its own registry
 * entry, so its price, cooldown and unlock level are its own.
 */
public final class BloodShotVolleyRules {
	/** What a release fires. */
	public enum Shot {
		PLAIN,
		GUIDED,
		MORTAR
	}

	/** Ticks of charge the Mortar needs, the same full charge its own cast asks ({@code BloodShotManip}). */
	public static final int MORTAR_CHARGE_TICKS = 40;
	/**
	 * Ticks between the charge's free pulses: every tick, so a press made soon after any other Sculpting's pulse opens the
	 * charge at once (a pulse waits out the last one's cadence) and a quick release always has a charge to fire.
	 */
	public static final int CHARGE_CADENCE = 1;
	/** How fast the caster walks while charging, as a share of their pace. */
	public static final double PACE = 0.7D;

	private BloodShotVolleyRules() {
	}

	/** {@link #onRelease(int, boolean, boolean, int)} at the Mortar's usual full charge. */
	public static Shot onRelease(int heldTicks, boolean guidedUnlocked, boolean mortarUnlocked) {
		return onRelease(heldTicks, guidedUnlocked, mortarUnlocked, MORTAR_CHARGE_TICKS);
	}

	/**
	 * What a release after {@code heldTicks} of charge fires: the Mortar at {@code mortarChargeTicks} or more when it is
	 * unlocked, otherwise the Guided shot when that is unlocked, otherwise the plain shot.
	 */
	public static Shot onRelease(int heldTicks, boolean guidedUnlocked, boolean mortarUnlocked, int mortarChargeTicks) {
		if (mortarUnlocked && fullyCharged(heldTicks, mortarChargeTicks)) return Shot.MORTAR;
		return guidedUnlocked ? Shot.GUIDED : Shot.PLAIN;
	}

	/** Whether {@code heldTicks} of charge reach the Mortar's full charge. */
	public static boolean fullyCharged(int heldTicks, int mortarChargeTicks) {
		return heldTicks >= Math.max(1, mortarChargeTicks);
	}
}

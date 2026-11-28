package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import java.util.function.DoublePredicate;

/**
 * The sheath's numbers (blood moveset, stage 3: Ductilis's school guard, on Sanguine Ward's kit), free of Minecraft
 * types. The guard keeps Sanguine Ward's own pool up (the R cast's: six points, one back a pulse) and, while held, pays
 * for each point the pool takes and turns whoever struck it into the school's charge.
 */
public final class SanguineSheathRules {
	/** Ticks between the hold's pulses: the R cast's own. */
	public static final int CADENCE = 20;
	/** A pulse that raises a fresh pool pays the R cast's price; a resumed pool or a later pulse pays the upkeep. */
	public static final double FRESH_ML = 40.0D, PULSE_ML = 10.0D;
	/** Blood paid for every point the pool absorbs while the sheath is held: the plain block's own rate. No Temper. */
	public static final double ML_PER_POINT = 4.0D;
	/** The walking pace the held sheath allows. */
	public static final double PACE = 0.6D;
	/** The Disrupted levels a striker the held sheath met is charged with (the Conductive Mark's tag until 2026-11-27). */
	public static final int STRIKER_CHARGE_LEVELS = 1;
	/** The owner of an absorbed shot is marked only within this many blocks. */
	public static final double SHOOTER_RANGE = 24.0D;
	/** How long a struck striker stays Disrupted. */
	public static final int DISRUPTED_TICKS = 10;

	private SanguineSheathRules() {
	}

	/** What a pulse costs before the cost ledger: the R cast's price when it raises a fresh pool, else the upkeep. */
	public static double pulsePrice(boolean fresh) {
		return fresh ? FRESH_ML : PULSE_ML;
	}

	/** The blood {@code points} absorbed cost. */
	public static double price(double points) {
		return Math.max(0.0D, points) * ML_PER_POINT;
	}

	/**
	 * How many of {@code wanted} points the pool may take, given what the player can pay ({@code canPay} asked of a
	 * price in mL): all of them when their price can be met, else the most whole points that can, else none.
	 */
	public static double affordable(double wanted, DoublePredicate canPay) {
		if (wanted <= 0.0D) return 0.0D;
		if (canPay.test(price(wanted))) return wanted;
		for (int points = (int) Math.floor(wanted); points > 0; points--) {
			if (canPay.test(price(points))) return points;
		}
		return 0.0D;
	}

	/** Whether the owner of a shot {@code distance} blocks away is close enough to be marked. */
	public static boolean marksShooter(double distance) {
		return distance <= SHOOTER_RANGE;
	}
}

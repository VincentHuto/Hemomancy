package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * The slip, Tenebris's school guard (blood moveset, stage 3), as plain numbers: Void Shroud peeling off in a blow's way.
 * While drawn and in shade, a direct blow or projectile from any side is taken off whole, paid as one pulse of Void
 * Shroud; the striker is Obscured and loses the caster, and the caster is Veiled. Then the slip is spent and re-forms,
 * and a striker it slipped once meets the plain block until its window is past. Also the timeline its look runs on.
 */
public final class VeilSlipRules {
	/** The upkeep while the slip is drawn, and how often it falls due: 2 mL every half second. */
	public static final double UPKEEP_ML = 2.0D;
	public static final int UPKEEP_CADENCE = 10;
	/** A slip's price: this much a point of the blow, never under {@link #MIN_PRICE}. */
	public static final double ML_PER_POINT = 4.0D;
	public static final double MIN_PRICE = 30.0D;
	/** The cadence a slip's one pulse reads its Temper band at: a second, so the band is the price's own. */
	public static final int PRICE_CADENCE = 20;
	/** What the plain block charges a point it blocks, and the share it blocks: the slip is never cheaper per point. */
	public static final double PLAIN_ML_PER_POINT = 4.0D;
	public static final double PLAIN_SHARE = 0.5D;
	/** Ticks a spent slip takes to re-form. Longer than the forget window and a mob's next swing. */
	public static final int RECHARGE_TICKS = 60;
	/** A striker slipped once meets the plain block for this long. */
	public static final int SAME_STRIKER_TICKS = 100;
	/** How long a slipped creature cannot take the caster again. */
	public static final int FORGET_TICKS = 40;
	/** How long the striker is Obscured, and how long the caster is Veiled by the slip. */
	public static final int OBSCURED_TICKS = 80;
	public static final int VEILED_TICKS = 40;
	/** A dry pulse takes off its work share of the blow, never less than this. */
	public static final double DRY_FLOOR = 0.75D;
	/** A boss is slipped by half: the rest of its blow lands. */
	public static final double BOSS_SHARE = 0.5D;
	/** The walking pace while the slip is drawn. */
	public static final double PACE = 0.6D;

	// ── The cue (VEIL_SLIP, attached to the caster) ──

	/** The slip drawn and holding: the sheath is whole. */
	public static final int CUE_DRAWN = 1;
	/** A blow slipped: the shed shade, then the sheath re-forming; {@code to} is where the blow came from. */
	public static final int CUE_SLIPPED = 2;
	/** Ticks a drawn cue lives, refreshed while the slip holds. */
	public static final int DRAWN_CUE_TICKS = 40;
	public static final int DRAWN_CUE_REFRESH = 20;

	// ── The look's timeline, ticks from the slip ──

	/** The shed strips peel off toward the blow. */
	public static final int STRUCK_END = 2;
	/** The cut through the shed shade opens. */
	public static final int HANG_END = 8;
	/** The strips fray and drift up. */
	public static final int FRAY_END = 16;
	/** The sheath has closed again: the slip is drawn. */
	public static final int REFORM_END = RECHARGE_TICKS;
	/** A drawn sheath closes over the shoulders and down the back in this many ticks. */
	public static final int RAISE_TICKS = 6;
	/** How wide round the struck side the spent sheath is missing as the re-forming begins, in radians either side. */
	public static final double GAP_HALF_ANGLE = Math.PI * 0.75D;

	private VeilSlipRules() {
	}

	// ── The look's curves, ticks from the phase's start ──

	/** How far a drawn sheath has closed, 0 to 1, {@code age} ticks after it was raised. */
	public static double raised(double age) {
		return HemoEasing.smoothstep(age / RAISE_TICKS);
	}

	/** How far the shed strips have peeled off toward the blow, 0 to 1: all of it in the struck phase. */
	public static double peel(double age) {
		if (age <= 0.0D) return 0.0D;
		return age >= STRUCK_END ? 1.0D : HemoEasing.easeInOutCubic(age / STRUCK_END);
	}

	/**
	 * How far the cut through the shed shade gapes, 0 to about 1.2: it opens through the hang with a {@code sin}
	 * overshoot, then closes as the strips fray.
	 */
	public static double cut(double age) {
		if (age <= STRUCK_END * 0.5D) return 0.0D;
		if (age < HANG_END) {
			double t = (age - STRUCK_END * 0.5D) / (HANG_END - STRUCK_END * 0.5D);
			return HemoEasing.smoothstep(Math.min(1.0D, t * 1.8D)) + 0.22D * Math.sin(Math.PI * t);
		}
		return 1.0D - HemoEasing.smoothstep((age - HANG_END) / (double) (FRAY_END - HANG_END));
	}

	/** How far the shed strips have frayed, 0 to 1: widths grow, alpha falls, they drift up. */
	public static double fray(double age) {
		return HemoEasing.smoothstep((age - HANG_END) / (double) (FRAY_END - HANG_END));
	}

	/** How far the spent sheath has crept back over the struck side, 0 to 1. */
	public static double reform(double age) {
		return HemoEasing.smoothstep((age - FRAY_END) / (double) (REFORM_END - FRAY_END));
	}

	/** Radians either side of the blow's direction where the spent sheath is still missing, {@code age} ticks from the slip. */
	public static double gapHalfAngle(double age) {
		return GAP_HALF_ANGLE * (1.0D - reform(age));
	}

	/** Blood the upkeep costs a second. */
	public static double upkeepMlPerSecond() {
		return UPKEEP_ML * 20.0D / UPKEEP_CADENCE;
	}

	/** Whether the upkeep falls due {@code sinceLast} ticks after the last one; the first falls due at the raise. */
	public static boolean upkeepDue(long sinceLast) {
		return sinceLast < 0 || sinceLast >= UPKEEP_CADENCE;
	}

	/** What slipping a blow of {@code points} costs. */
	public static double price(double points) {
		return Math.max(MIN_PRICE, ML_PER_POINT * Math.max(0.0D, points));
	}

	/** What the slip charges for each point it takes off a blow of {@code points} at full work. */
	public static double pricePerPointTaken(double points, boolean boss) {
		double taken = taken(points, 1.0D, boss);
		return taken <= 0.0D ? Double.POSITIVE_INFINITY : price(points) / taken;
	}

	/** What the plain block charges for each point it takes off. */
	public static double plainPricePerPointTaken() {
		return PLAIN_ML_PER_POINT;
	}

	/**
	 * The points the slip takes off a blow of {@code amount}: the whole of it (half from a boss), by the pulse's
	 * {@code workScale} when it ran dry, never under {@link #DRY_FLOOR}.
	 */
	public static float taken(double amount, double workScale, boolean boss) {
		if (amount <= 0.0D) return 0.0F;
		double work = Math.max(DRY_FLOOR, Math.min(1.0D, workScale));
		return (float) (amount * (boss ? BOSS_SHARE : 1.0D) * work);
	}

	/** Whether a slip spent at {@code spentAt} has re-formed by {@code now}. */
	public static boolean drawn(long spentAt, long now) {
		return spentAt == Long.MIN_VALUE || now - spentAt >= RECHARGE_TICKS;
	}

	/** Whether a striker slipped at {@code slippedAt} is still within its window at {@code now}: it meets the plain block. */
	public static boolean recentlySlipped(long slippedAt, long now) {
		return slippedAt != Long.MIN_VALUE && now - slippedAt < SAME_STRIKER_TICKS;
	}
}

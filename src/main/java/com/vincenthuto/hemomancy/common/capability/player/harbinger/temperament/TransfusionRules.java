package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import java.util.Locale;

/**
 * Temperament transfusion (stage 1, Degree 3): a sitter in the Transfusion Chair takes a studied creature's blood and
 * grown alignment moves from the body's other schools toward the donor's Tempers. Seven in ten points taken land; the
 * rest are lost. A day's allowance is five points or a twentieth of the grown body, whichever is more, and always
 * drips over 1,000 ticks from 500 mL. Arrays are indexed by {@link EnumBloodTemper#ordinal()}. Only grown alignment is
 * read here: scar alignment is lent, never moved. Negative alignment is not body: it never gives and is never counted.
 */
public final class TransfusionRules {
	public static final int GATE_DEGREE = 3;
	public static final long DAY_TICKS = 24_000L;
	public static final float FLAT_ALLOWANCE = 5.0F;
	public static final float ALLOWANCE_SHARE = 0.05F;
	public static final float KEPT = 0.70F;
	public static final int DRIP_TICKS = 1_000;
	public static final int PULSE_TICKS = 20;
	/** The share of the day's allowance one pulse moves: 0.02, fifty pulses to a full drip. */
	public static final float PULSE_SHARE = (float) PULSE_TICKS / DRIP_TICKS;
	public static final double FULL_ML = 500.0D;
	public static final int ASSIMILATING_TICKS = 6_000;
	public static final float INTERRUPT_DAMAGE = 4.0F;

	private static final String MESSAGE_PREFIX = "message.hemomancy.transfusion.";

	/** Why the chair will not open the line, checked in this order. */
	public enum Refusal { NONE, BELOW_DEGREE, DORMANT, ASSIMILATING, NO_CANNULA, NO_DONOR, NO_TEMPER, UNREAD, CLOTTED, NOTHING_TO_MOVE, SPENT }

	/** The grown alignment after a move, the points taken from the other schools and the points that landed. */
	public record Shift(float[] after, float taken, float landed) {
	}

	private TransfusionRules() {
	}

	/** The grown body: every school above zero, added up. */
	public static float total(float[] grown) {
		float total = 0.0F;
		for (float value : grown) total += Math.max(0.0F, value);
		return total;
	}

	/** The day's allowance in points: five, or a twentieth of the grown body when that is more. */
	public static float allowance(float[] grown) {
		return Math.max(FLAT_ALLOWANCE, ALLOWANCE_SHARE * total(grown));
	}

	/** The share of the day's allowance left after {@code elapsed} ticks of refilling from {@code share}. */
	public static float refilled(float share, long elapsed) {
		float refill = Math.max(0L, elapsed) / (float) DAY_TICKS;
		return Math.min(1.0F, Math.max(0.0F, share) + refill);
	}

	/** True when the donor has a school and some other school is grown above zero to give. */
	public static boolean movable(float[] grown, boolean[] donor) {
		return donorCount(donor) > 0 && givable(grown, donor) > 0.0F;
	}

	/**
	 * Takes up to {@code points} from the non-donor schools in proportion to what each holds above zero, never more
	 * than they hold in all, and adds {@link #KEPT} of what was taken evenly over the donor schools. The input is left
	 * alone.
	 */
	public static Shift shift(float[] grown, boolean[] donor, float points) {
		float[] after = grown.clone();
		int donors = donorCount(donor);
		float givable = givable(grown, donor);
		if (donors == 0 || givable <= 0.0F || !(points > 0.0F)) return new Shift(after, 0.0F, 0.0F);
		float taken = Math.min(points, givable);
		for (int i = 0; i < after.length; i++) {
			if (isDonor(donor, i) || grown[i] <= 0.0F) continue;
			after[i] = grown[i] - taken * (grown[i] / givable);
		}
		float landed = KEPT * taken;
		float each = landed / donors;
		for (int i = 0; i < after.length; i++) {
			if (isDonor(donor, i)) after[i] = grown[i] + each;
		}
		return new Shift(after, taken, landed);
	}

	/** What a full sitting would do: the budget left, held to the fresh blood on the line. */
	public static Shift preview(float[] grown, boolean[] donor, float budgetShare, double freshMl) {
		if (budgetShare <= 0.0F || freshMl <= 0.0D) return shift(grown, donor, 0.0F);
		double blood = Math.min(1.0D, freshMl / (FULL_ML * budgetShare));
		return shift(grown, donor, (float) (allowance(grown) * budgetShare * blood));
	}

	/** True only when a memory is in reach now and would not be after the move. */
	public static boolean losesReach(float before, float after, float scar, double alignLevel) {
		return before + scar >= alignLevel && after + scar < alignLevel;
	}

	/** The first reason the chair refuses, or {@link Refusal#NONE}. */
	public static Refusal refusal(boolean degree, boolean active, boolean assimilating, boolean cannula, boolean donor,
			boolean tempered, boolean read, double freshMl, boolean movable, float budgetShare) {
		if (!degree) return Refusal.BELOW_DEGREE;
		if (!active) return Refusal.DORMANT;
		if (assimilating) return Refusal.ASSIMILATING;
		if (!cannula) return Refusal.NO_CANNULA;
		if (!donor) return Refusal.NO_DONOR;
		if (!tempered) return Refusal.NO_TEMPER;
		if (!read) return Refusal.UNREAD;
		if (freshMl <= 0.0D) return Refusal.CLOTTED;
		if (!movable) return Refusal.NOTHING_TO_MOVE;
		if (budgetShare <= 0.0F) return Refusal.SPENT;
		return Refusal.NONE;
	}

	/** The lang key the sitter reads for a refusal; {@link Refusal#NONE} is the line opening. */
	public static String messageKey(Refusal refusal) {
		if (refusal == Refusal.NONE) return MESSAGE_PREFIX + "started";
		return MESSAGE_PREFIX + refusal.name().toLowerCase(Locale.ROOT);
	}

	private static float givable(float[] grown, boolean[] donor) {
		float givable = 0.0F;
		for (int i = 0; i < grown.length; i++) {
			if (!isDonor(donor, i)) givable += Math.max(0.0F, grown[i]);
		}
		return givable;
	}

	private static int donorCount(boolean[] donor) {
		int count = 0;
		for (boolean school : donor) if (school) count++;
		return count;
	}

	private static boolean isDonor(boolean[] donor, int index) {
		return index < donor.length && donor[index];
	}
}

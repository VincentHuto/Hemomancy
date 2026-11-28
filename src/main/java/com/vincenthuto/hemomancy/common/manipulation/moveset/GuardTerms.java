package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;

import javax.annotation.Nullable;

/**
 * What a guard asks of {@link GuardService#meet} (blood moveset, stage 3): the plain block's arithmetic at the share,
 * price and arc a school guard gives, paid by the plain block's own source or by the guard's owner. Built from
 * {@link #plain()} with one method per term.
 *
 * @param share      the share of a met hit taken off, 0 to 1
 * @param mlPerPoint blood paid for each point taken off
 * @param arcDegrees how far either side of the look a hit still counts as met; 180 meets a hit from any side
 * @param owner      the memory that pays, as one priced pulse on the Sculpting pulse path (its gates, cost ledger and
 *                   Temper; a dry pulse takes off less); null pays through the plain block's own source, burning no
 *                   Temper
 */
public record GuardTerms(double share, double mlPerPoint, double arcDegrees, @Nullable BloodManipulation owner) {
	public GuardTerms {
		share = Math.max(0.0D, Math.min(1.0D, share));
		mlPerPoint = Math.max(0.0D, mlPerPoint);
		arcDegrees = Math.max(0.0D, Math.min(180.0D, arcDegrees));
	}

	/** The plain block's own terms, from {@link MovesetTuning} now. */
	public static GuardTerms plain() {
		MovesetTuning tuning = MovesetTuning.get();
		return new GuardTerms(tuning.guardBlockShare(), tuning.guardMlPerPoint(), tuning.guardArcDegrees(), null);
	}

	public GuardTerms share(double share) {
		return new GuardTerms(share, mlPerPoint, arcDegrees, owner);
	}

	public GuardTerms price(double mlPerPoint) {
		return new GuardTerms(share, mlPerPoint, arcDegrees, owner);
	}

	public GuardTerms arc(double arcDegrees) {
		return new GuardTerms(share, mlPerPoint, arcDegrees, owner);
	}

	/** Paid by {@code owner}'s pulse instead of the plain block's source. */
	public GuardTerms paidBy(@Nullable BloodManipulation owner) {
		return new GuardTerms(share, mlPerPoint, arcDegrees, owner);
	}
}

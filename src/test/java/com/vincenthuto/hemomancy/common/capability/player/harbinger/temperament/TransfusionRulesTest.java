package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionRules.Refusal;

class TransfusionRulesTest {
	private static final boolean[] ANIMUS = donor(0);

	@Test
	void theAllowanceIsFivePointsOrATwentiethOfTheBody() {
		assertEquals(5f, TransfusionRules.allowance(new float[] {20, 0, 0, 0, 20, 0, 0, 0}));
		assertEquals(5f, TransfusionRules.allowance(new float[] {50, 0, 0, 0, 50, 0, 0, 0}));
		assertEquals(10f, TransfusionRules.allowance(new float[] {0, 0, 0, 0, 200, 0, 0, 0}));
		assertEquals(20f, TransfusionRules.allowance(new float[] {100, 100, 100, 100, 0, 0, 0, 0}));
		assertEquals(5f, TransfusionRules.allowance(new float[] {30, 0, 0, 0, -30, 0, 0, 0}), "a negative school is not body");
	}

	@Test
	void threeInTenAreLost() {
		var s = TransfusionRules.shift(new float[] {0, 0, 0, 0, 200, 0, 0, 0}, ANIMUS, 10f);
		assertArrayEquals(new float[] {7, 0, 0, 0, 190, 0, 0, 0}, s.after(), 1e-4f);
		assertEquals(10f, s.taken(), 1e-4f);
		assertEquals(7f, s.landed(), 1e-4f);
	}

	@Test
	void theOtherSchoolsGiveInProportion() {
		var s = TransfusionRules.shift(new float[] {0, 0, 0, 0, 60, 0, 40, 0}, ANIMUS, 10f);
		assertArrayEquals(new float[] {7, 0, 0, 0, 54, 0, 36, 0}, s.after(), 1e-4f);
	}

	@Test
	void twoDonorSchoolsShareWhatLands() {
		var s = TransfusionRules.shift(new float[] {100, 0, 0, 0, 0, 0, 0, 0}, donor(4, 7), 10f);
		assertArrayEquals(new float[] {90, 0, 0, 0, 3.5f, 0, 0, 3.5f}, s.after(), 1e-4f);
	}

	@Test
	void aSchoolNeverGivesMoreThanItHolds() {
		var s = TransfusionRules.shift(new float[] {0, 0, 0, 0, 3, 0, 0, 0}, ANIMUS, 10f);
		assertArrayEquals(new float[] {2.1f, 0, 0, 0, 0, 0, 0, 0}, s.after(), 1e-4f);
		assertEquals(3f, s.taken(), 1e-4f);
	}

	@Test
	void aNegativeSchoolGivesNothingAndADonorBelowZeroIsAddedTo() {
		var s = TransfusionRules.shift(new float[] {-3, 0, 0, 0, -3, 0, 10, 0}, ANIMUS, 5f);
		assertArrayEquals(new float[] {0.5f, 0, 0, 0, -3, 0, 5, 0}, s.after(), 1e-4f);
	}

	@Test
	void nothingMovesWhenOnlyTheDonorsSchoolsAreGrown() {
		float[] grown = {50, 0, 0, 0, 0, 0, 0, 0};
		assertFalse(TransfusionRules.movable(grown, ANIMUS));
		var s = TransfusionRules.shift(grown, ANIMUS, 5f);
		assertArrayEquals(grown, s.after(), 0f);
		assertEquals(0f, s.taken());
		assertEquals(0f, s.landed());
		assertFalse(TransfusionRules.movable(new float[] {0, 0, 0, 0, 50, 0, 0, 0}, new boolean[8]), "a donor with no Temper");
		assertTrue(TransfusionRules.movable(new float[] {0, 0, 0, 0, 50, 0, 0, 0}, ANIMUS));
	}

	@Test
	void theShiftLeavesItsInputAlone() {
		float[] grown = {0, 0, 0, 0, 60, 0, 40, 0};
		boolean[] donor = donor(0);
		TransfusionRules.shift(grown, donor, 10f);
		assertArrayEquals(new float[] {0, 0, 0, 0, 60, 0, 40, 0}, grown, 0f);
		assertArrayEquals(donor(0), donor);
	}

	@Test
	void theBudgetRefillsOverADay() {
		assertEquals(1f, TransfusionRules.refilled(0.5f, 12_000L), 1e-6f);
		assertEquals(0.25f, TransfusionRules.refilled(0f, 6_000L), 1e-6f);
		assertEquals(1f, TransfusionRules.refilled(0.9f, 48_000L), 1e-6f);
	}

	@Test
	void aFullAllowanceIsFiftyPulsesAndFiveHundredMillilitres() {
		assertEquals(1_000, TransfusionRules.DRIP_TICKS);
		assertEquals(0.02f, TransfusionRules.PULSE_SHARE, 1e-6f);
		assertEquals(500.0D, TransfusionRules.FULL_ML);
		assertEquals(0.70f, TransfusionRules.KEPT);
		assertEquals(6_000, TransfusionRules.ASSIMILATING_TICKS);
		assertEquals(24_000L, TransfusionRules.DAY_TICKS);
	}

	@Test
	void thePreviewIsHeldToTheBudgetAndTheBlood() {
		float[] grown = {0, 0, 0, 0, 200, 0, 0, 0};
		assertEquals(10f, TransfusionRules.preview(grown, ANIMUS, 1f, 500.0D).taken(), 1e-4f);
		assertEquals(5f, TransfusionRules.preview(grown, ANIMUS, 0.5f, 500.0D).taken(), 1e-4f);
		assertEquals(5f, TransfusionRules.preview(grown, ANIMUS, 1f, 250.0D).taken(), 1e-4f, "half a bag moves half");
		assertEquals(0f, TransfusionRules.preview(grown, ANIMUS, 0f, 500.0D).taken(), 1e-6f, "a spent budget moves nothing");
	}

	@Test
	void aMemoryLosesReachOnlyWhenItHadIt() {
		assertTrue(TransfusionRules.losesReach(80f, 74f, 0f, 75.0D));
		assertFalse(TransfusionRules.losesReach(80f, 74f, 2f, 75.0D), "a scar holds it");
		assertFalse(TransfusionRules.losesReach(70f, 60f, 0f, 75.0D), "already out of reach");
	}

	@Test
	void theChairRefusesInOrderAndSaysWhy() {
		assertEquals(Refusal.NONE, TransfusionRules.refusal(true, true, false, true, true, true, true, 500, true, 1f));
		assertEquals(Refusal.BELOW_DEGREE, TransfusionRules.refusal(false, false, true, false, false, false, false, 0, false, 0f));
		assertEquals(Refusal.DORMANT, TransfusionRules.refusal(true, false, true, false, false, false, false, 0, false, 0f));
		assertEquals(Refusal.ASSIMILATING, TransfusionRules.refusal(true, true, true, false, false, false, false, 0, false, 0f));
		assertEquals(Refusal.NO_CANNULA, TransfusionRules.refusal(true, true, false, false, false, false, false, 0, false, 0f));
		assertEquals(Refusal.NO_DONOR, TransfusionRules.refusal(true, true, false, true, false, false, false, 0, false, 0f));
		assertEquals(Refusal.NO_TEMPER, TransfusionRules.refusal(true, true, false, true, true, false, false, 0, false, 0f));
		assertEquals(Refusal.UNREAD, TransfusionRules.refusal(true, true, false, true, true, true, false, 0, false, 0f));
		assertEquals(Refusal.CLOTTED, TransfusionRules.refusal(true, true, false, true, true, true, true, 0, false, 0f));
		assertEquals(Refusal.NOTHING_TO_MOVE, TransfusionRules.refusal(true, true, false, true, true, true, true, 500, false, 0f));
		assertEquals(Refusal.SPENT, TransfusionRules.refusal(true, true, false, true, true, true, true, 500, true, 0f));
		assertEquals("message.hemomancy.transfusion.started", TransfusionRules.messageKey(Refusal.NONE));
		assertEquals("message.hemomancy.transfusion.unread", TransfusionRules.messageKey(Refusal.UNREAD));
		assertEquals("message.hemomancy.transfusion.below_degree", TransfusionRules.messageKey(Refusal.BELOW_DEGREE));
	}

	private static boolean[] donor(int... ordinals) {
		boolean[] d = new boolean[8];
		for (int o : ordinals) d[o] = true;
		return d;
	}
}

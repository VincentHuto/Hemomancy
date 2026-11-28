package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Tenebris): the slip's and the step's looks run on named, ordered timelines. */
class TenebrisLookRulesTest {
	private static final double EPS = 1.0E-9D;

	@Test
	void theSlipsPhasesAreOrderedAndItsSheathReformsByTheRecharge() {
		assertTrue(0 < VeilSlipRules.STRUCK_END && VeilSlipRules.STRUCK_END < VeilSlipRules.HANG_END
				&& VeilSlipRules.HANG_END < VeilSlipRules.FRAY_END && VeilSlipRules.FRAY_END < VeilSlipRules.REFORM_END);
		assertEquals(VeilSlipRules.RECHARGE_TICKS, VeilSlipRules.REFORM_END, "the sheath closes as the slip is drawn again");
		assertEquals(1.0D, VeilSlipRules.raised(VeilSlipRules.RAISE_TICKS), EPS);
	}

	@Test
	void theStripsPeelInTheStruckPhaseAndFrayAfterTheHang() {
		assertEquals(0.0D, VeilSlipRules.peel(0), EPS);
		assertEquals(1.0D, VeilSlipRules.peel(VeilSlipRules.STRUCK_END), EPS);
		assertEquals(0.0D, VeilSlipRules.fray(VeilSlipRules.HANG_END), EPS);
		assertEquals(1.0D, VeilSlipRules.fray(VeilSlipRules.FRAY_END), EPS);
	}

	@Test
	void theCutOvershootsThroughTheHangAndClosesWithTheFray() {
		double widest = 0;
		for (double age = 0; age <= VeilSlipRules.HANG_END; age += 0.25) widest = Math.max(widest, VeilSlipRules.cut(age));
		assertTrue(widest > 1.0D, "the cut opens past its rest with a sin overshoot");
		assertEquals(1.0D, VeilSlipRules.cut(VeilSlipRules.HANG_END), 1.0E-6D, "it is whole at the hang's end, no jump");
		assertEquals(0.0D, VeilSlipRules.cut(VeilSlipRules.FRAY_END), EPS);
	}

	@Test
	void theSpentGapClosesOverTheRecharge() {
		assertEquals(VeilSlipRules.GAP_HALF_ANGLE, VeilSlipRules.gapHalfAngle(VeilSlipRules.FRAY_END), EPS);
		assertTrue(VeilSlipRules.gapHalfAngle(30) < VeilSlipRules.gapHalfAngle(20));
		assertEquals(0.0D, VeilSlipRules.gapHalfAngle(VeilSlipRules.REFORM_END), EPS);
	}

	@Test
	void theStepSinksRunsAndRisesInOrder() {
		assertTrue(ShadeStepRules.RUN_START < ShadeStepRules.SINK_END && ShadeStepRules.RISE_START <= ShadeStepRules.RUN_END
				&& ShadeStepRules.RISE_END < ShadeStepRules.FRAY_END);
		assertEquals(1.0D, ShadeStepRules.sink(ShadeStepRules.SINK_END), EPS);
		assertEquals(0.0D, ShadeStepRules.runHead(ShadeStepRules.RUN_START), EPS);
		assertEquals(1.0D, ShadeStepRules.runHead(ShadeStepRules.RUN_END), EPS);
		for (double age = 0; age <= ShadeStepRules.FRAY_END; age += 0.5)
			assertTrue(ShadeStepRules.runTail(age) <= ShadeStepRules.runHead(age) + EPS, "the tail never passes the head");
		assertEquals(1.0D, ShadeStepRules.runTail(ShadeStepRules.RUN_END + ShadeStepRules.RUN_TAIL_LAG), EPS);
		assertEquals(0.0D, ShadeStepRules.rise(ShadeStepRules.RISE_START), EPS);
		assertEquals(1.0D, ShadeStepRules.rise(ShadeStepRules.RISE_END), EPS);
		assertEquals(0.0D, ShadeStepRules.fray(ShadeStepRules.RISE_END), EPS);
		assertEquals(1.0D, ShadeStepRules.fray(ShadeStepRules.FRAY_END), EPS);
	}

	@Test
	void theRunBowsToItsSeededSideAndMeetsBothEnds() {
		assertEquals(-ShadeStepRules.RUN_BOW, ShadeStepRules.bow(0, 0.5D), EPS);
		assertEquals(ShadeStepRules.RUN_BOW, ShadeStepRules.bow(1, 0.5D), EPS);
		assertEquals(0.0D, ShadeStepRules.bow(1, 0.0D), EPS);
		assertEquals(0.0D, ShadeStepRules.bow(0, 1.0D), 1.0E-6D);
	}
}

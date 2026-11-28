package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Stare, Deadly Gaze as a heavy (blood moveset, stage 3): its charge, its line and its capped stall. */
class DeadlyGazeStareRulesTest {
	@Test
	void theStallLastsSixtyTicksOnAMobAndTwentyOnAPlayerThenFortyWithNoStare() {
		assertEquals(60, DeadlyGazeStareRules.stallTicks(false));
		assertEquals(20, DeadlyGazeStareRules.stallTicks(true));
		assertTrue(DeadlyGazeStareRules.stalls(100L, 159L, false));
		assertFalse(DeadlyGazeStareRules.stalls(100L, 160L, false));
		assertFalse(DeadlyGazeStareRules.stalls(100L, 120L, true));
		long spared = DeadlyGazeStareRules.sparedUntil(100L, false);
		assertEquals(200L, spared);
		assertFalse(DeadlyGazeStareRules.mayStare(spared, 199L));
		assertTrue(DeadlyGazeStareRules.mayStare(spared, 200L));
		assertEquals(160L, DeadlyGazeStareRules.sparedUntil(100L, true));
		assertTrue(DeadlyGazeStareRules.mayStare(-1L, 0L));
	}

	@Test
	void theChargeFillsOverFortyTicksAndStaresFromHalf() {
		assertEquals(0.0D, DeadlyGazeStareRules.charge(0L), 1.0E-9D);
		assertEquals(0.5D, DeadlyGazeStareRules.charge(20L), 1.0E-9D);
		assertEquals(1.0D, DeadlyGazeStareRules.charge(400L), 1.0E-9D);
		assertFalse(DeadlyGazeStareRules.stares(0.49D));
		assertTrue(DeadlyGazeStareRules.stares(0.5D));
		assertFalse(DeadlyGazeStareRules.casts(0.49D), "a quick release fizzles before payment");
		assertTrue(DeadlyGazeStareRules.casts(0.5D));
	}

	@Test
	void theLineReachesTwelveAndTwentyMoreAtFullCharge() {
		assertEquals(22.0D, DeadlyGazeStareRules.range(0.5D), 1.0E-9D);
		assertEquals(32.0D, DeadlyGazeStareRules.range(1.0D), 1.0E-9D);
		assertEquals(5.0D, DeadlyGazeStareRules.STARE_ML, 1.0E-9D);
	}
}

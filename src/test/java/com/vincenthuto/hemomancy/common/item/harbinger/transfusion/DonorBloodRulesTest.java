package com.vincenthuto.hemomancy.common.item.harbinger.transfusion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DonorBloodRulesTest {

	@Test
	void aSacIsFreshForFiveMinutesThenClotsByTheLevelClock() {
		assertEquals(500.0D, DonorBloodRules.sacFreshMl(500.0D, 0L, 6_000L), 1e-9D);
		assertEquals(450.0D, DonorBloodRules.sacFreshMl(500.0D, 0L, 7_200L), 1e-9D);
		assertEquals(0.0D, DonorBloodRules.sacFreshMl(500.0D, 0L, 72_000L), 1e-9D);
	}

	@Test
	void aTickEatsTwentyFiveMillilitresADayAndNeverGoesBelowNothing() {
		assertEquals(225.0D, DonorBloodRules.tickMl(250.0D, 0L, 24_000L), 1e-9D);
		assertEquals(0.0D, DonorBloodRules.tickMl(10.0D, 0L, 24_000L), 1e-9D);
	}

	@Test
	void anEmptyTickStarvesADayAfterItsStamp() {
		assertFalse(DonorBloodRules.tickStarved(0.0D, 0L, 23_999L));
		assertTrue(DonorBloodRules.tickStarved(0.0D, 0L, 24_000L));
		assertFalse(DonorBloodRules.tickStarved(10.0D, 0L, 48_000L), "a tick that still carries blood lives");
	}

	@Test
	void aFullSacCostsTheCreatureTwentyFiveVigor() {
		assertEquals(25.0D, DonorBloodRules.vigorCost(500.0D), 1e-9D);
		assertEquals(12.5D, DonorBloodRules.vigorCost(250.0D), 1e-9D);
	}
}

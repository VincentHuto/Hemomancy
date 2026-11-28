package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The sheath, Ductilis's school guard (blood moveset, stage 3): its pulse prices and what an absorbed point costs. */
class SanguineSheathRulesTest {
	@Test
	void aFreshPoolPaysTheRCastAndLaterPulsesTheUpkeep() {
		assertEquals(40.0D, SanguineSheathRules.pulsePrice(true), 1.0E-9D);
		assertEquals(10.0D, SanguineSheathRules.pulsePrice(false), 1.0E-9D);
		assertEquals(20, SanguineSheathRules.CADENCE, "the R cast's own pulse");
		assertEquals(0.6D, SanguineSheathRules.PACE, 1.0E-9D);
	}

	@Test
	void eachAbsorbedPointCostsFourMillilitres() {
		assertEquals(4.0D, SanguineSheathRules.price(1.0D), 1.0E-9D);
		assertEquals(14.0D, SanguineSheathRules.price(3.5D), 1.0E-9D);
		assertEquals(0.0D, SanguineSheathRules.price(-2.0D), 1.0E-9D);
	}

	@Test
	void thePoolTakesOnlyThePointsThatCanBePaid() {
		assertEquals(3.5D, SanguineSheathRules.affordable(3.5D, price -> true), 1.0E-9D);
		assertEquals(2.0D, SanguineSheathRules.affordable(3.5D, price -> price <= 9.0D), 1.0E-9D);
		assertEquals(0.0D, SanguineSheathRules.affordable(3.5D, price -> false), 1.0E-9D);
		assertEquals(0.0D, SanguineSheathRules.affordable(0.0D, price -> true), 1.0E-9D);
	}

	@Test
	void aShooterIsMarkedWithinTwentyFourBlocks() {
		assertTrue(SanguineSheathRules.marksShooter(24.0D));
		assertFalse(SanguineSheathRules.marksShooter(24.1D));
		assertEquals(1, SanguineSheathRules.STRIKER_CHARGE_LEVELS);
	}
}

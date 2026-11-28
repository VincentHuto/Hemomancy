package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Tenebris): the one shade rule every Tenebris reader asks. */
class ShadeRulesTest {
	@Test
	void sevenIsShadeAndEightIsNot() {
		assertTrue(ShadeRules.dark(0, false));
		assertTrue(ShadeRules.dark(7, false));
		assertFalse(ShadeRules.dark(8, false));
		assertFalse(ShadeRules.dark(15, false));
	}

	@Test
	void syntheticDarkIsAlwaysShade() {
		for (int light = 0; light <= 15; light++) assertTrue(ShadeRules.dark(light, true), "light " + light);
	}

	@Test
	void anOlderReaderMayNameItsOwnLimit() {
		assertTrue(ShadeRules.dark(4, 4, false));
		assertFalse(ShadeRules.dark(5, 4, false));
		assertTrue(ShadeRules.dark(15, 4, true));
	}

	@Test
	void theSkyDarkensByTheHourAndTheWeather() {
		assertEquals(0, ShadeRules.skyDarken(0.0F, 0.0F, 0.0F), "noon");
		assertEquals(11, ShadeRules.skyDarken(0.0F, 0.0F, 0.5F), "midnight");
		assertTrue(ShadeRules.dark(15 - ShadeRules.skyDarken(0.0F, 0.0F, 0.5F), false), "a clear night outdoors is shade");
		assertTrue(ShadeRules.skyDarken(1.0F, 1.0F, 0.0F) > ShadeRules.skyDarken(0.0F, 0.0F, 0.0F), "a storm darkens noon");
	}

	@Test
	void phantasmalBloodlustLetsOnlyTheStepLandInTheLight() {
		assertTrue(ShadeRules.stepLanding(15, false, true), "the step lands anywhere with the set");
		assertFalse(ShadeRules.stepLanding(15, false, false));
		assertTrue(ShadeRules.stepLanding(7, false, false));
		assertFalse(ShadeRules.slipHolds(15, false), "no set lets the slip work in the light");
		assertTrue(ShadeRules.slipHolds(15, true));
	}
}

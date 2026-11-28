package com.vincenthuto.hemomancy.common.manipulation.ferric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The needle flick, Ferric's light (blood moveset, stage 3): its price, its pace and its hit. */
class NeedleFlickRulesTest {
	@Test
	void aFlickCostsEightAndCoolsEightTicks() {
		assertEquals(8.0D, NeedleFlickRules.PRICE, 1.0E-9D);
		assertEquals(8, NeedleFlickRules.COOLDOWN_TICKS);
		assertEquals(20.0D, NeedleFlickRules.bloodPerSecond(), 1.0E-9D);
	}

	@Test
	void aFlickLandsThreeTimesMastery() {
		assertEquals(3.0D, Math.ceil(NeedleFlickRules.baseDamage(1.0D) * NeedleFlickRules.SPEED - 1.0E-9D), 1.0E-9D);
		assertEquals(6.0D, NeedleFlickRules.baseDamage(2.0D) * NeedleFlickRules.SPEED, 1.0E-9D);
		assertEquals(7.5D, NeedleFlickRules.damagePerSecond(1.0D), 1.0E-9D);
	}

	@Test
	void theLooksPhasesAreInOrder() {
		assertTrue(0 < NeedleFlickRules.FORGE_END && NeedleFlickRules.FORGE_END < NeedleFlickRules.SNAP_END
				&& NeedleFlickRules.SNAP_END < NeedleFlickRules.FRAY_END);
	}
}

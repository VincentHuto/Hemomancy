package com.vincenthuto.hemomancy.common.encounter.carve;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ChamberCrackRulesTest {
	@Test
	void aimedAtTheCrack() {
		assertTrue(ChamberCrackRules.aimed(180.0F, -30.0F));
	}

	@Test
	void aimedWrapsAcrossTheYawSeam() {
		assertTrue(ChamberCrackRules.aimed(-178.0F, -30.0F));
		assertTrue(ChamberCrackRules.aimed(538.0F, -30.0F));
	}

	@Test
	void notAimedAtTheFloor() {
		assertFalse(ChamberCrackRules.aimed(180.0F, 60.0F));
	}

	@Test
	void theGashReachesTwelveDegreesAcross() {
		assertTrue(ChamberCrackRules.aimed(180.0F, -30.0F + 11.0F));
		assertFalse(ChamberCrackRules.aimed(180.0F, -30.0F + 13.0F));
		assertFalse(ChamberCrackRules.aimed(0.0F, -30.0F), "facing the gate looks away from it");
	}

	@Test
	void aimedAnywhereAlongTheGash() {
		// the Arbor hides the middle, so the tears a player can see sit well off the centre
		assertTrue(ChamberCrackRules.aimed(180.0F - 20.0F, -30.0F), "the tear left of the trunk");
		assertTrue(ChamberCrackRules.aimed(180.0F + 20.0F, -30.0F), "the tear right of the trunk");
	}

	@Test
	void notAimedPastTheGashesEnds() {
		assertFalse(ChamberCrackRules.aimed(180.0F - 45.0F, -30.0F));
		assertFalse(ChamberCrackRules.aimed(180.0F + 45.0F, -30.0F));
	}
}

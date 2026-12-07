package com.vincenthuto.hemomancy.common.manipulation.verb.strand;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Round two P5: what each level of the strand skill line is worth, and where each one stops. */
class StrandSkillsTest {
	@Test
	void longStrandAddsATenthALevelToThree() {
		assertEquals(1.0D, StrandSkills.lengthScale(0), 1.0E-9D);
		assertEquals(1.1D, StrandSkills.lengthScale(1), 1.0E-9D);
		assertEquals(1.3D, StrandSkills.lengthScale(3), 1.0E-9D);
		assertEquals(1.3D, StrandSkills.lengthScale(9), 1.0E-9D, "past its cap");
		assertEquals(1.0D, StrandSkills.lengthScale(-2), 1.0E-9D, "below nothing");
	}

	@Test
	void tautLineTightensTheLashToTwo() {
		assertEquals(1.0D, StrandSkills.taut(0), 1.0E-9D);
		assertEquals(1.4D, StrandSkills.taut(2), 1.0E-9D);
		assertEquals(1.4D, StrandSkills.taut(3), 1.0E-9D);
	}

	@Test
	void whipcrackRaisesAccentDamageAndStateToThree() {
		assertEquals(1.0D, StrandSkills.accentDamage(0), 1.0E-9D);
		assertEquals(1.45D, StrandSkills.accentDamage(3), 1.0E-9D);
		assertEquals(1.6D, StrandSkills.accentState(3), 1.0E-9D);
		assertEquals(1.45D, StrandSkills.accentDamage(4), 1.0E-9D);
	}

	@Test
	void freeHandGivesBackPaceButNeverPastWalking() {
		assertEquals(0.5D, StrandSkills.pace(0.5D, 0), 1.0E-9D);
		assertEquals(0.8D, StrandSkills.pace(0.5D, 3), 1.0E-9D);
		assertEquals(1.0D, StrandSkills.pace(0.8D, 3), 1.0E-9D, "a lash at full Free Hand is past walking");
		assertEquals(1.0D, StrandSkills.pace(1.0D, 2), 1.0E-9D, "a form that already walks stays at walking");
	}

	@Test
	void deepBrandLastsLongerToTwo() {
		assertEquals(BrandRules.BRAND_TICKS, StrandSkills.brandTicks(0));
		assertEquals(900, StrandSkills.brandTicks(1));
		assertEquals(1200, StrandSkills.brandTicks(2));
		assertEquals(1200, StrandSkills.brandTicks(5), "past its cap");
	}

	@Test
	void theTwinCostsHalfAgain() {
		assertEquals(30.0D, StrandSkills.pulseCost(20.0D, true), 1.0E-9D);
		assertEquals(20.0D, StrandSkills.pulseCost(20.0D, false), 1.0E-9D);
	}
}

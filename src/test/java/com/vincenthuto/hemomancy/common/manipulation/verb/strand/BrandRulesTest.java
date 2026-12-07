package com.vincenthuto.hemomancy.common.manipulation.verb.strand;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Track 12: Blood Binding's brand holds until it lapses. */
class BrandRulesTest {
	@Test
	void aBrandHoldsUntilItLapses() {
		assertTrue(BrandRules.holds(100, 99));
		assertFalse(BrandRules.holds(100, 100));
	}
}

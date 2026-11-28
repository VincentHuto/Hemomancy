package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Crystalline Bloom as Congeatio's spender: damage by the Rime a body carries, and its caps. */
class CrystallineBloomRulesTest {
	private static final float EPSILON = 1.0E-4F;

	@Test
	void noRimeIsNoTargetAndNoDamage() {
		assertFalse(CrystallineBloomRules.target(0));
		assertEquals(0.0F, CrystallineBloomRules.damage(20.0F, 1.0D, 0, Float.MAX_VALUE));
		assertTrue(CrystallineBloomRules.target(1));
	}

	@Test
	void threeLevelsAreAQuarterOfCurrentHealth() {
		assertEquals(5.0F, CrystallineBloomRules.damage(20.0F, 1.0D, 3, Float.MAX_VALUE), EPSILON);
		assertEquals(5.0F / 3.0F, CrystallineBloomRules.damage(20.0F, 1.0D, 1, Float.MAX_VALUE), EPSILON);
	}

	@Test
	void fiveLevelsAreFortyOnePointSevenPercent() {
		assertEquals(20.0F * 0.25F * 5.0F / 3.0F, CrystallineBloomRules.damage(20.0F, 1.0D, 5, Float.MAX_VALUE), EPSILON);
		assertEquals(CrystallineBloomRules.damage(20.0F, 1.0D, 5, Float.MAX_VALUE),
				CrystallineBloomRules.damage(20.0F, 1.0D, 9, Float.MAX_VALUE), EPSILON, "levels count up to five");
	}

	@Test
	void bossesAndBigBodiesAreCapped() {
		assertEquals(12.0F, CrystallineBloomRules.cap(true, 300.0F));
		assertEquals(20.0F, CrystallineBloomRules.cap(false, 101.0F));
		assertEquals(Float.MAX_VALUE, CrystallineBloomRules.cap(false, 100.0F));
		assertEquals(12.0F, CrystallineBloomRules.damage(1000.0F, 1.0D, 3, CrystallineBloomRules.cap(true, 1000.0F)), EPSILON);
		assertEquals(20.0F, CrystallineBloomRules.damage(1000.0F, 1.0D, 3, CrystallineBloomRules.cap(false, 1000.0F)), EPSILON);
	}
}

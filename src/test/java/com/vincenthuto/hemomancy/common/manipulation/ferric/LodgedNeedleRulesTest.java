package com.vincenthuto.hemomancy.common.manipulation.ferric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lodged needles (blood moveset, stage 3): the count a body carries beside its Lodestone, and what each needle is worth. */
class LodgedNeedleRulesTest {
	@Test
	void aNeedleAddsOneUpToThreeOrFiveRaised() {
		assertEquals(3, LodgedNeedleRules.cap(false));
		assertEquals(5, LodgedNeedleRules.cap(true));
		int count = 0;
		for (int i = 0; i < 4; i++) count = LodgedNeedleRules.lodge(count, LodgedNeedleRules.cap(false), false);
		assertEquals(3, count, "four needles past the cap of three");
		count = 0;
		for (int i = 0; i < 6; i++) count = LodgedNeedleRules.lodge(count, LodgedNeedleRules.cap(true), false);
		assertEquals(5, count, "six needles past the raised cap of five");
		assertEquals(5, LodgedNeedleRules.lodge(5, 3, false), "a count above the builder's cap was lowered");
	}

	@Test
	void aVolleyLodgesOneNeedleABody() {
		int count = LodgedNeedleRules.lodge(0, 3, false);
		assertEquals(1, count);
		assertEquals(1, LodgedNeedleRules.lodge(count, 3, true), "a second needle of one volley lodged");
	}

	@Test
	void aHitThatIsNoNeedleKeepsTheCount() {
		assertEquals(2, LodgedNeedleRules.otherHit(2));
		assertEquals(0, LodgedNeedleRules.otherHit(0));
	}

	@Test
	void spendingGoesToNothingAndNoFurther() {
		assertEquals(0, LodgedNeedleRules.spend(3, 3));
		assertEquals(2, LodgedNeedleRules.spend(3, 1));
		assertEquals(0, LodgedNeedleRules.spend(1, 4));
		assertFalse(LodgedNeedleRules.needled(LodgedNeedleRules.spend(2, 2)));
		assertTrue(LodgedNeedleRules.needled(1));
	}

	@Test
	void thePillarPullsHarderANeedle() {
		assertEquals(1.0D, LodgedNeedleRules.pillarMultiplier(false, 0), 1.0E-9D);
		assertEquals(1.5D, LodgedNeedleRules.pillarMultiplier(true, 0), 1.0E-9D);
		assertEquals(1.65D, LodgedNeedleRules.pillarMultiplier(true, 1), 1.0E-9D);
		assertEquals(2.25D, LodgedNeedleRules.pillarMultiplier(true, 5), 1.0E-9D);
		assertEquals(0.22D * 2.25D, LodgedNeedleRules.pillarPull(true, 5), 1.0E-9D);
		assertEquals(20, LodgedNeedleRules.pinTicks(2));
	}

	@Test
	void theCollapseReachesABlockFurtherANeedleToFive() {
		assertEquals(0.0D, LodgedNeedleRules.collapseReach(0), 1.0E-9D);
		assertEquals(1.0D, LodgedNeedleRules.collapseReach(1), 1.0E-9D);
		assertEquals(4.0D, LodgedNeedleRules.collapseReach(4), 1.0E-9D);
		assertEquals(5.0D, LodgedNeedleRules.collapseReach(5), 1.0E-9D);
		assertEquals(5.0D, LodgedNeedleRules.collapseReach(9), 1.0E-9D);
	}

	@Test
	void theThrowAndTheLancePinGrowANeedle() {
		assertEquals(0.4D, LodgedNeedleRules.throwSpeed(0), 1.0E-9D);
		assertEquals(0.7D, LodgedNeedleRules.throwSpeed(3), 1.0E-9D);
		assertEquals(20, LodgedNeedleRules.lancePinTicks(0));
		assertEquals(35, LodgedNeedleRules.lancePinTicks(3));
		assertEquals(45, LodgedNeedleRules.lancePinTicks(5));
		assertEquals(45, LodgedNeedleRules.lancePinTicks(9));
	}

	@Test
	void theShaftsSinkInWithAnOvershootAndRipOut() {
		assertEquals(0.0D, LodgedNeedleRules.arrive(0), 1.0E-9D);
		assertTrue(LodgedNeedleRules.arrive(LodgedNeedleRules.ARRIVE_TICKS / 2.0D) > 0.5D);
		assertEquals(1.0D, LodgedNeedleRules.arrive(LodgedNeedleRules.ARRIVE_TICKS), 1.0E-9D);
		assertEquals(0.0D, LodgedNeedleRules.spent(0), 1.0E-9D);
		assertEquals(1.0D, LodgedNeedleRules.spent(LodgedNeedleRules.SPENT_TICKS), 1.0E-9D);
		double[] seat = LodgedNeedleRules.seat(42, 1);
		assertTrue(seat[0] >= 1.0D - LodgedNeedleRules.SHAFT_BAND && seat[0] <= 1.0D, "a shaft sat below the body's upper two thirds");
		double[] again = LodgedNeedleRules.seat(42, 1);
		assertEquals(seat[1], again[1], 1.0E-12D, "a shaft's seat is not seeded");
	}
}

package com.vincenthuto.hemomancy.common.manipulation.mortem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Mortem): the reaping cut's numbers. */
class ReapingCutRulesTest {
	@Test
	void eachCutAddsFortyTicksOfBloodLossToACapOfTwoHundred() {
		assertEquals(40, ReapingCutRules.bloodLoss(0, false));
		assertEquals(120, ReapingCutRules.bloodLoss(80, false));
		assertEquals(200, ReapingCutRules.bloodLoss(180, false), "Blood Loss never stacks past its cap");
		assertEquals(200, ReapingCutRules.bloodLoss(200, false));
		assertEquals(25, ReapingCutRules.bloodLoss(0, true), "a dry cut adds less");
	}

	@Test
	void theThirdCutInsideThirtyTicksReapsAndStartsTheCountAgain() {
		int first = ReapingCutRules.nextCut(0, Long.MAX_VALUE);
		assertEquals(1, first);
		int second = ReapingCutRules.nextCut(first, 8);
		assertEquals(2, second);
		int third = ReapingCutRules.nextCut(second, 16);
		assertEquals(3, third);
		assertTrue(ReapingCutRules.reaps(third));
		assertFalse(ReapingCutRules.reaps(second));
		assertEquals(1, ReapingCutRules.nextCut(third, 24), "after a reap the count starts over");
		assertEquals(3, ReapingCutRules.nextCut(2, ReapingCutRules.REAP_WINDOW), "the window's last tick still reaps");
		assertEquals(1, ReapingCutRules.nextCut(2, ReapingCutRules.REAP_WINDOW + 1), "a string past its window starts over");
	}

	@Test
	void aCutRecoversInEightTicks() {
		assertEquals(8, ReapingCutRules.CADENCE);
		assertFalse(ReapingCutRules.recovered(7));
		assertTrue(ReapingCutRules.recovered(8));
		assertTrue(ReapingCutRules.recovered(Long.MAX_VALUE));
		assertEquals(25.0D, ReapingCutRules.PRICE * 20.0D / ReapingCutRules.CADENCE, 1.0E-9D, "25 mL a second: the 1-a-second band");
	}

	@Test
	void aDryCutLandsAtSevenTenths() {
		assertEquals(1.0F, ReapingCutRules.damage(1.0D, false), 1.0E-6F);
		assertEquals(0.7F, ReapingCutRules.damage(1.0D, true), 1.0E-6F);
		assertEquals(1.5F, ReapingCutRules.damage(1.5D, false), 1.0E-6F, "Crimson Mastery scales the cut");
	}

	@Test
	void theCrescentSpansSeventyDegreesAndAlternatesSides() {
		double[][] right = ReapingCutRules.crescent(1);
		double[][] left = ReapingCutRules.crescent(-1);
		assertEquals(4, right.length, "three swept segments");
		assertTrue(right[0][0] > 0.0D && right[3][0] < 0.0D, "a swing from the right ends on the left");
		assertTrue(left[0][0] < 0.0D && left[3][0] > 0.0D);
		double half = Math.toDegrees(Math.atan2(Math.abs(right[0][0]), right[0][1]));
		assertEquals(ReapingCutRules.ARC_DEGREES / 2.0D, half, 1.0E-6D);
		assertEquals(1, ReapingCutRules.side(1));
		assertEquals(-1, ReapingCutRules.side(2));
		assertTrue(ReapingCutRules.alongSwing(2.0D, 1) < ReapingCutRules.alongSwing(-2.0D, 1), "the right is cut first from the right");
	}

	/** A run is pruned exactly when its next cut would start over, so pruning never changes which cut lands. */
	@Test
	void aRunLapsesWhenItsNextCutStartsOver() {
		assertFalse(ReapingCutRules.lapsed(ReapingCutRules.REAP_WINDOW), "the window's last tick still counts");
		assertTrue(ReapingCutRules.lapsed(ReapingCutRules.REAP_WINDOW + 1L));
		for (long since = 0; since <= ReapingCutRules.REAP_WINDOW + 5L; since++) {
			assertEquals(ReapingCutRules.lapsed(since), ReapingCutRules.nextCut(1, since) == 1,
					"a lapsed run and a fresh first cut agree at " + since);
		}
	}
}

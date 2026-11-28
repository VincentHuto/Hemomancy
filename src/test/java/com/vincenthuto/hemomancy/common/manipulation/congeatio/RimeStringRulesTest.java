package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Congeatio's light, the rime string: its beats, its flurries and their splashes. */
class RimeStringRulesTest {
	private static final double EPSILON = 1.0E-9D;

	@Test
	void aTapTenToEighteenTicksAfterABeatAdvancesTheString() {
		assertEquals(1, RimeStringRules.next(0, Long.MAX_VALUE));
		assertEquals(2, RimeStringRules.next(1, 10));
		assertEquals(3, RimeStringRules.next(2, 18));
		assertEquals(1, RimeStringRules.next(1, 19), "a late tap starts the string again");
	}

	@Test
	void aTapUnderTenTicksIsDroppedNeverQueued() {
		assertEquals(0, RimeStringRules.next(1, 9));
		assertEquals(0, RimeStringRules.next(2, 2));
	}

	@Test
	void theFanIsTheThirdBeatAndThenTheStringRests() {
		assertTrue(RimeStringRules.fan(3));
		assertFalse(RimeStringRules.fan(2));
		assertArrayEquals(new double[] {-25.0D, 0.0D, 25.0D}, RimeStringRules.spread(3), EPSILON);
		assertArrayEquals(new double[] {0.0D}, RimeStringRules.spread(1), EPSILON);
		assertEquals(0, RimeStringRules.next(3, 9), "a tap in the rest after the fan is dropped");
		assertEquals(1, RimeStringRules.next(3, 10), "the string starts again after the rest");
	}

	@Test
	void aFlurryBurstsBySixBlocksAndWidensAsItFlies() {
		assertEquals(5.6D, RimeStringRules.reach(), EPSILON);
		assertEquals(0.3D, RimeStringRules.box(0), EPSILON);
		assertEquals(0.75D, RimeStringRules.box(RimeStringRules.FLURRY_LIFE_TICKS), EPSILON);
		assertEquals(RimeStringRules.Burst.NONE, RimeStringRules.burst(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, 3));
		assertEquals(RimeStringRules.Burst.SPENT,
				RimeStringRules.burst(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, RimeStringRules.FLURRY_LIFE_TICKS));
	}

	@Test
	void aFlurryBurstsOnWhicheverItMeetsFirst() {
		assertEquals(RimeStringRules.Burst.BODY, RimeStringRules.burst(0.4D, 1.0D, 1));
		assertEquals(RimeStringRules.Burst.BLOCK, RimeStringRules.burst(1.2D, 1.0D, 1));
		assertEquals(RimeStringRules.Burst.BLOCK, RimeStringRules.burst(Double.POSITIVE_INFINITY, 0.5D, 4));
	}

	@Test
	void eachBodyInASplashTakesOneDamageAndOneRimeAndTwoWet() {
		assertEquals(1.75D, RimeStringRules.splash(1), EPSILON);
		assertEquals(1.75D, RimeStringRules.splash(2), EPSILON);
		assertEquals(1.0D, RimeStringRules.splash(3), EPSILON);
		assertEquals(1.0F, RimeStringRules.SPLASH_DAMAGE);
		assertEquals(1, RimeStringRules.rime(false));
		assertEquals(2, RimeStringRules.rime(true));
		assertTrue(RimeStringRules.inSplash(1.75D, 1.75D));
		assertFalse(RimeStringRules.inSplash(1.76D, 1.75D));
	}

	@Test
	void theStringCostsFourFourEight() {
		assertEquals(4.0D, RimeStringRules.price(1), EPSILON);
		assertEquals(4.0D, RimeStringRules.price(2), EPSILON);
		assertEquals(8.0D, RimeStringRules.price(3), EPSILON);
		assertEquals(1, RimeStringRules.creditedUses(3));
		assertEquals(0, RimeStringRules.creditedUses(1));
	}

	@Test
	void everyTapIsTakenWhileTheOwnerIsKnown() {
		assertTrue(RimeStringRules.taken(true), "a beat, a drop, a rest tap and a fizzle are all taken");
		assertFalse(RimeStringRules.taken(false), "only an unknown owner lets the whip answer");
	}
}

package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The needle family's heavy (blood moveset, stage 3): the quick release, the hold's needles, and homing. */
class NeedleVolleyGestureRulesTest {
	private static final int WINDOW = MovesetTuning.DEFAULT.quickReleaseTicks();

	@Test
	void aReleaseInsideTheSharedWindowIsTheBurstOrTheFan() {
		assertEquals(NeedleVolleyGestureRules.Release.BURST, NeedleVolleyGestureRules.release(WINDOW - 1, false));
		assertEquals(NeedleVolleyGestureRules.Release.FAN, NeedleVolleyGestureRules.release(WINDOW - 1, true));
		assertEquals(NeedleVolleyGestureRules.Release.VOLLEY, NeedleVolleyGestureRules.release(WINDOW, true));
	}

	@Test
	void theBurstAndTheFanArePricedAndShareACooldown() {
		assertEquals(50.0D, NeedleVolleyGestureRules.BURST_PRICE, 1.0E-9D);
		assertEquals(60.0D, NeedleVolleyGestureRules.FAN_PRICE, 1.0E-9D);
		assertEquals(40, NeedleVolleyGestureRules.GESTURE_COOLDOWN_TICKS);
		assertEquals(5, NeedleVolleyGestureRules.BURST_NEEDLES);
		assertEquals(7, NeedleVolleyGestureRules.FAN_NEEDLES);
		assertEquals(-25.0F, NeedleVolleyGestureRules.fanYaw(0), 1.0E-4F);
		assertEquals(25.0F, NeedleVolleyGestureRules.fanYaw(NeedleVolleyGestureRules.FAN_NEEDLES - 1), 1.0E-4F);
	}

	@Test
	void theHoldFormsItsFirstNeedleAtTheWindowThenOneAPulseToSix() {
		assertFalse(NeedleVolleyGestureRules.formsNeedle(WINDOW - 1, 0));
		assertTrue(NeedleVolleyGestureRules.formsNeedle(WINDOW, 0));
		assertFalse(NeedleVolleyGestureRules.formsNeedle(WINDOW + 5, 1));
		assertTrue(NeedleVolleyGestureRules.formsNeedle(WINDOW + NeedleVolleyGestureRules.HOLD_CADENCE, 1));
		assertFalse(NeedleVolleyGestureRules.formsNeedle(WINDOW + 6 * NeedleVolleyGestureRules.HOLD_CADENCE, 6), "a seventh needle formed");
	}

	@Test
	void holdNeedlesArePlainBeforeTheLance() {
		assertEquals(0.5D, NeedleVolleyGestureRules.holdBase(false), 1.0E-9D);
		assertEquals(4.0D, NeedleVolleyGestureRules.hit(NeedleVolleyGestureRules.holdBase(false), NeedleVolleyGestureRules.holdSpeed(false)), 1.0E-9D);
		assertEquals(6.0D, NeedleVolleyGestureRules.hit(NeedleVolleyGestureRules.holdBase(true), NeedleVolleyGestureRules.holdSpeed(true)), 1.0E-9D);
	}

	@Test
	void theHoldBeatsTheFlickASecond() {
		assertEquals(8.0D, NeedleVolleyGestureRules.holdDamagePerSecond(false), 1.0E-9D);
		assertEquals(12.0D, NeedleVolleyGestureRules.holdDamagePerSecond(true), 1.0E-9D);
		assertEquals(7.5D, NeedleVolleyGestureRules.burstDamagePerSecond(), 1.0E-9D);
		assertTrue(NeedleVolleyGestureRules.holdDamagePerSecond(false) > NeedleFlickRules.damagePerSecond(1.0D));
	}

	@Test
	void aHomingNeedleTurnsAtMostItsTurnATick() {
		double[] east = {1.0D, 0.0D, 0.0D};
		double[] turned = NeedleVolleyGestureRules.turnToward(east, new double[] {0.0D, 0.0D, 1.0D}, NeedleVolleyGestureRules.HOMING_TURN);
		assertEquals(NeedleVolleyGestureRules.HOMING_TURN, NeedleVolleyGestureRules.degreesBetween(east, turned), 1.0E-6D);
		double[] near = {1.0D, 0.0D, 0.05D};
		double[] close = NeedleVolleyGestureRules.turnToward(east, near, NeedleVolleyGestureRules.HOMING_TURN);
		assertEquals(0.0D, NeedleVolleyGestureRules.degreesBetween(close, near), 1.0E-6D);
	}
}

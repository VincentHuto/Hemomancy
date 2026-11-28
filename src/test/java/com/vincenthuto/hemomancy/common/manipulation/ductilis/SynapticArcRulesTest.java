package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The arc tap, Ductilis's school light (blood moveset, stage 3): its circuit, its re-mark limit, its pace and price. */
class SynapticArcRulesTest {
	@Test
	void aSecondTapOnTheSameBodyWithinTwentyTicksClosesTheCircuit() {
		assertTrue(SynapticArcRules.closesCircuit(7, 100L, 7, 114L));
		assertTrue(SynapticArcRules.closesCircuit(7, 100L, 7, 120L));
		assertFalse(SynapticArcRules.closesCircuit(7, 100L, 7, 121L), "21 ticks is too late");
		assertFalse(SynapticArcRules.closesCircuit(7, 100L, 8, 110L), "a different body opens no circuit");
		assertFalse(SynapticArcRules.closesCircuit(-1, 100L, 7, 110L), "a tap that struck nothing opens no circuit");
		assertEquals(1, SynapticArcRules.CIRCUIT_CHARGE_LEVELS);
	}

	@Test
	void oneBodyIsNotCircuitMarkedAgainWithinFortyTicks() {
		assertTrue(SynapticArcRules.mayMark(-1L, 0L));
		assertFalse(SynapticArcRules.mayMark(100L, 139L));
		assertTrue(SynapticArcRules.mayMark(100L, 140L));
	}

	@Test
	void tapsAreTwelveTicksApart() {
		assertTrue(SynapticArcRules.ready(-1L, 5L));
		assertFalse(SynapticArcRules.ready(100L, 111L));
		assertTrue(SynapticArcRules.ready(100L, 112L));
		assertEquals(8, SynapticArcRules.readyIn(100L, 104L));
		assertEquals(0, SynapticArcRules.readyIn(100L, 130L));
	}

	@Test
	void aTapIsOneAndAHalfMasteryForEightMillilitres() {
		assertEquals(8.0D, SynapticArcRules.TAP_ML, 1.0E-9D);
		assertEquals(1.5F, SynapticArcRules.damage(false, 1.0D, 1.0D), 1.0E-6F);
		assertEquals(2.5F, SynapticArcRules.damage(true, 1.0D, 1.0D), 1.0E-6F);
		assertEquals(3.0F, SynapticArcRules.damage(false, 2.0D, 1.0D), 1.0E-6F);
		assertEquals(0.75F, SynapticArcRules.damage(false, 1.0D, 0.5D), 1.0E-6F, "a dry tap lands softer by its work share");
		assertEquals(7.0D, SynapticArcRules.RANGE, 1.0E-9D);
		assertEquals(0.72D, SynapticArcRules.CONE_DOT, 1.0E-9D);
	}
}

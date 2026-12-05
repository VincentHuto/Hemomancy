package com.vincenthuto.hemomancy.common.item.harbinger.tool;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The glance: the wrist rises over seven ticks and falls the same way; an action latches it down until a new press. */
class CrasisGlanceRulesTest {
	private static final float EPS = 1.0E-4F;

	@Test
	void theWristRisesOverSevenTicksAndFallsTheSameWay() {
		float level = 0.0F;
		for (int i = 0; i < CrasisGlanceRules.RAISE_TICKS; i++) level = CrasisGlanceRules.step(level, true);
		assertEquals(1.0F, level, EPS);
		assertEquals(1.0F, CrasisGlanceRules.step(level, true), EPS, "held up, it stays up");
		for (int i = 0; i < CrasisGlanceRules.RAISE_TICKS; i++) level = CrasisGlanceRules.step(level, false);
		assertEquals(0.0F, level, EPS);
		assertEquals(0.0F, CrasisGlanceRules.step(level, false), EPS);
	}

	@Test
	void theRiseIsEased() {
		assertEquals(0.0F, CrasisGlanceRules.eased(0.0F), EPS);
		assertEquals(0.5F, CrasisGlanceRules.eased(0.5F), EPS);
		assertEquals(1.0F, CrasisGlanceRules.eased(1.0F), EPS);
		assertTrue(CrasisGlanceRules.eased(0.2F) < 0.2F, "it starts slow");
	}

	@Test
	void aHitIsTheHurtTimeRising() {
		assertTrue(CrasisGlanceRules.hitTaken(0, 9), "a fresh hit raises the hurt time, whatever tick reads it");
		assertTrue(CrasisGlanceRules.hitTaken(3, 9), "a second hit before the first wears off");
		assertFalse(CrasisGlanceRules.hitTaken(9, 8), "the hurt time running down is no new hit");
		assertFalse(CrasisGlanceRules.hitTaken(0, 0));
	}

	@Test
	void anActionLatchesTheWristDownUntilTheKeyIsPressedAgain() {
		assertTrue(CrasisGlanceRules.raising(true, false));
		assertFalse(CrasisGlanceRules.raising(true, true), "held through an action, it stays down");
		assertFalse(CrasisGlanceRules.latched(true, false), "letting go clears the latch");
		assertTrue(CrasisGlanceRules.latched(true, true), "still held, the latch holds");
	}
}

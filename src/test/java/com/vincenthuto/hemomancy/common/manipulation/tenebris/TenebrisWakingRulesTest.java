package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tenebris blood woken (ground blood, stage 3): the shade's timing, the field's scans, the shadow's pulses and the cues. */
class TenebrisWakingRulesTest {
	@Test
	void theApprovedNumbers() {
		assertEquals(60, TenebrisWakingRules.FIELD_TICKS);
		assertEquals(120, TenebrisWakingRules.SHADOW_TICKS);
		assertEquals(6, TenebrisWakingRules.PULSES);
		assertEquals(SympathyRules.REACH, TenebrisWakingRules.FIELD_REACH, 1.0E-9D);
		assertTrue(TenebrisWakingRules.SHADE_TICKS <= SympathyRules.TURNED_TICKS, "the shade outlasts the longest turn");
		assertEquals(0, TenebrisWakingRules.SHADE_GAP % SympathyRules.ROLL_TICKS, "the shade's gap is not a whole number of visits");
		assertTrue(TenebrisWakingRules.HOST_VEILED > 2 * SympathyRules.ROLL_TICKS, "the Veil lapses between two visits");
		assertTrue(TenebrisWakingRules.HOST_VEILED < 3 * SympathyRules.ROLL_TICKS + 10, "the Veil lingers long after the spiller steps out");
		assertEquals(SympathyRules.majorTargets(20.0F), TenebrisWakingRules.shadows(20.0F));
		assertEquals(SympathyRules.majorDamage(40.0F), TenebrisWakingRules.pulse(40.0F) * TenebrisWakingRules.PULSES, 1.0E-5F);
	}

	@Test
	void aShadowPulsesSixTimesOverItsLife() {
		int done = 0;
		for (long age = 0; age <= TenebrisWakingRules.SHADOW_TICKS + 40; age++) {
			if (TenebrisWakingRules.pulsesNow(age, done)) done++;
		}
		assertEquals(TenebrisWakingRules.PULSES, done);
		assertFalse(TenebrisWakingRules.pulsesNow(TenebrisWakingRules.PULSE_GAP - 1, 0), "a shadow pulsed before its first gap");
		assertTrue(TenebrisWakingRules.pulsesNow(TenebrisWakingRules.SHADOW_TICKS, TenebrisWakingRules.PULSES - 1), "the last pulse fell after its life");
	}

	@Test
	void theFieldLooksAgainOnItsGap() {
		assertFalse(TenebrisWakingRules.scansNow(0), "the field looked twice as it rose");
		assertTrue(TenebrisWakingRules.scansNow(TenebrisWakingRules.FIELD_SCAN_GAP));
		assertFalse(TenebrisWakingRules.scansNow(TenebrisWakingRules.FIELD_SCAN_GAP + 1));
	}

	@Test
	void theCuesCarryWhatTheLooksRead() {
		for (int facing = 0; facing < 6; facing++) {
			int cue = TenebrisWakingRules.facingCue(facing);
			assertTrue(cue >= 1 && cue <= 6);
			assertFalse(TenebrisWakingRules.touchCue(cue));
			assertEquals(facing, TenebrisWakingRules.facingOf(cue));
		}
		assertTrue(TenebrisWakingRules.touchCue(TenebrisWakingRules.TOUCH_CUE));
	}
}

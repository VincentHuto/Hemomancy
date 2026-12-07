package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Mortem blood woken (ground blood, stage 3): the rot's and the mould's numbers, the fruiting body's pulses and its
 * seeding, and the looks' cue counts.
 */
class MortemWakingRulesTest {
	@Test
	void theApprovedNumbers() {
		assertEquals(100, MortemWakingRules.ROT_TICKS);
		assertEquals(100, MortemWakingRules.MOLD_TICKS);
		assertEquals(3.0F, MortemWakingRules.REOPEN_DAMAGE);
		assertEquals(1, MortemWakingRules.REOPEN_DELAY, "the wound reopens the tick after the hit");
		assertEquals(120, MortemWakingRules.FRUIT_TICKS);
		assertEquals(6, MortemWakingRules.PULSES);
		assertEquals(3.0F, MortemWakingRules.SEED_DAMAGE);
		assertEquals(SympathyRules.REACH, MortemWakingRules.SEED_REACH, 1.0E-9D);
		assertTrue(MortemWakingRules.ROT_TICKS <= SympathyRules.TURNED_TICKS, "the rot outlasts the longest turn");
		assertEquals(MortemWakingRules.FRUIT_TICKS, MortemWakingRules.PULSE_GAP * MortemWakingRules.PULSES);
	}

	@Test
	void theFruitingBodyDealsTheMajorDamageOverItsPulses() {
		for (float ml : new float[] {0.0F, 10.0F, 20.0F, 64.0F, 300.0F}) {
			assertEquals(SympathyRules.majorDamage(ml), MortemWakingRules.pulse(ml) * MortemWakingRules.PULSES, 1.0E-4F);
			assertEquals(SympathyRules.majorTargets(ml), MortemWakingRules.seeds(ml));
		}
	}

	@Test
	void itPulsesOnceEachGapAndNoMore() {
		int done = 0;
		for (long age = 0; age <= MortemWakingRules.FRUIT_TICKS + 40; age++) {
			if (MortemWakingRules.pulsesNow(age, done)) {
				assertEquals((long) (done + 1) * MortemWakingRules.PULSE_GAP, age, "a pulse came off its beat");
				done++;
			}
		}
		assertEquals(MortemWakingRules.PULSES, done);
		assertFalse(MortemWakingRules.pulsesNow(0, 0), "a fruiting body wounds nothing as it takes hold");
	}

	@Test
	void aReopeningLandsWhenItIsDue() {
		assertFalse(MortemWakingRules.reopens(-1L, 500L), "no hit, no reopening");
		assertFalse(MortemWakingRules.reopens(101L, 100L));
		assertTrue(MortemWakingRules.reopens(101L, 101L));
		assertTrue(MortemWakingRules.reopens(101L, 140L));
	}

	@Test
	void theCuesCarryTheFacingAndTheTouch() {
		for (int facing = 0; facing < 6; facing++) {
			int cue = MortemWakingRules.facingCue(facing);
			assertTrue(cue >= 1 && cue <= 6);
			assertEquals(facing, MortemWakingRules.facingOf(cue));
			assertFalse(MortemWakingRules.touchCue(cue));
		}
		assertTrue(MortemWakingRules.touchCue(MortemWakingRules.TOUCH_CUE));
	}
}

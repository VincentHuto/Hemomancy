package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.support.EnglishText;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The readiness a moveset slot's move reports (the owner's decision, 2026-11-27: every fallback is visible). */
class MoveReadinessTest {
	@Test
	void readyCarriesNoReasonAndNoRest() {
		MoveReadiness ready = MoveReadiness.READY;
		assertTrue(ready.ready());
		assertNull(ready.reason());
		assertNull(ready.reasonKey());
		assertFalse(ready.cooling());
		assertEquals(0.0F, ready.sweep());
		assertEquals(ready, new MoveReadiness(true, "ignored", 5, 9), "a ready move keeps no reason or rest");
	}

	@Test
	void aMoveThatCannotAnswerSaysWhy() {
		MoveReadiness shade = MoveReadiness.not("needs_shade");
		assertFalse(shade.ready());
		assertEquals("hud.hemomancy.moveset.reason.needs_shade", shade.reasonKey());
		assertFalse(shade.cooling(), "a place condition is not a rest");
		assertThrows(IllegalArgumentException.class, () -> new MoveReadiness(false, null, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> MoveReadiness.not(" "));
		assertEquals(MoveReadiness.READY, MoveReadiness.unless(true, "needs_shade"));
		assertEquals(shade, MoveReadiness.unless(false, "needs_shade"));
	}

	@Test
	void aCooldownIsNotReadyUntilItRunsOutAndSweepsWhatIsLeft() {
		assertEquals(MoveReadiness.READY, MoveReadiness.cooling(0, 40));
		assertEquals(MoveReadiness.READY, MoveReadiness.cooling(-3, 40));
		MoveReadiness half = MoveReadiness.cooling(20, 40);
		assertFalse(half.ready());
		assertTrue(half.cooling());
		assertEquals("hud.hemomancy.moveset.reason.cooling", half.reasonKey());
		assertEquals(0.5F, half.sweep(), 1.0E-6F);
		// A rest longer than its stated length (a mirror stamped with the jet's burn) sweeps from full.
		MoveReadiness over = MoveReadiness.cooling(60, 40);
		assertEquals(60, over.total());
		assertEquals(1.0F, over.sweep(), 1.0E-6F);
		MoveReadiness reforming = MoveReadiness.cooling("re_forming", 30, 60);
		assertTrue(reforming.cooling() && "re_forming".equals(reforming.reason()), "a rest under its own reason still sweeps");
	}

	@Test
	void theFirstUnreadyCheckInThePressOrderIsTheOneShown() {
		MoveReadiness air = MoveReadiness.not(MoveReadiness.IN_THE_AIR);
		MoveReadiness cooling = MoveReadiness.cooling(10, 20);
		assertEquals(air, MoveReadiness.first(MoveReadiness.READY, air, cooling));
		assertEquals(cooling, MoveReadiness.first(cooling, air));
		assertEquals(MoveReadiness.READY, MoveReadiness.first(MoveReadiness.READY, null, MoveReadiness.READY));
	}

	/** Every reason a school move gives has its words; they stay short enough for the HUD's reasons' row. */
	@Test
	void everyReasonHasShortPlainWords() {
		for (String reason : List.of("cooling", "needs_shade", "re_forming", "in_the_air", "in_water", "low_blood", "no_floor",
				"aim_at_a_block", "no_foe", "nothing_to_push", "no_charged_body", "cannot_run", "no_ground", "hold_in_the_air",
				"pledge_resting", "nothing_to_take")) {
			String words = EnglishText.of(MoveReadiness.KEY_PREFIX + reason);
			assertTrue(!words.isBlank() && words.length() <= 16, "the reason " + reason + " is too long for the row: " + words);
		}
	}
}

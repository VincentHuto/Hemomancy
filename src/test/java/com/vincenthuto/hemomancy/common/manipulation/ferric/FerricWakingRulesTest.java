package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ferric blood woken (ground blood, stage 3): the snap's lodestone pull, the clash's window, the plates' fold and crush,
 * and the looks' cue counts.
 */
class FerricWakingRulesTest {
	@Test
	void theApprovedNumbers() {
		assertEquals(100, FerricWakingRules.FIELD_TICKS);
		assertEquals(2, FerricWakingRules.SNAPPED);
		assertEquals(3.0F, FerricWakingRules.CLASH_DAMAGE);
		assertEquals(10, FerricWakingRules.CLASH_TICKS);
		assertEquals(40, FerricWakingRules.FOLD_TICKS);
		assertTrue(FerricWakingRules.FIELD_TICKS <= SympathyRules.TURNED_TICKS, "the filings outlast the longest turn");
	}

	@Test
	void theSnapPullsHarderAsTheyClose() {
		assertEquals(FerricWakingRules.SNAP_LEAST, FerricWakingRules.snapSpeed(8.0D), 1.0E-9D);
		assertEquals(FerricWakingRules.SNAP_MOST, FerricWakingRules.snapSpeed(1.0D), 1.0E-9D);
		assertEquals(FerricWakingRules.SNAP_MOST, FerricWakingRules.snapSpeed(0.0D), 1.0E-9D);
		assertTrue(FerricWakingRules.snapSpeed(2.0D) > FerricWakingRules.snapSpeed(3.0D));
		assertEquals(0.4D, FerricWakingRules.pairStep(0.8D), 1.0E-9D, "two close bodies are drawn only to the middle");
		assertEquals(0.3D, FerricWakingRules.loneStep(0.3D), 1.0E-9D, "a lone body is drawn no further than its point");
		assertEquals(FerricWakingRules.SNAP_LEAST, FerricWakingRules.pairStep(8.0D), 1.0E-9D);
	}

	@Test
	void twoBodiesAtTheEdgeOfReachCanMeetInTime() {
		// Each is drawn at least the least pull a tick; between them they close twice that.
		double gap = SympathyRules.REACH * 2.0D;
		int ticks = 0;
		while (ticks < 100) {
			gap -= 2.0D * FerricWakingRules.pairStep(gap);
			ticks++;
			// Two husks' boxes meet when their middles are this near.
			if (gap <= 0.75D) break;
		}
		assertTrue(FerricWakingRules.inTime(ticks), "two bodies eight blocks apart need " + ticks + " ticks to meet");
		assertFalse(FerricWakingRules.inTime(FerricWakingRules.CLASH_TICKS + 1));
	}

	@Test
	void thePlatesCloseSlowlyThenSlamAndCrushForTheMajorDamage() {
		assertEquals(0.0D, FerricWakingRules.closed(0.0D), 1.0E-9D);
		assertEquals(1.0D, FerricWakingRules.closed(FerricWakingRules.FOLD_TICKS), 1.0E-9D);
		double half = FerricWakingRules.closed(FerricWakingRules.FOLD_TICKS / 2.0D);
		assertTrue(half < 0.35D, "half the fold closed " + half);
		double lastTick = 1.0D - FerricWakingRules.closed(FerricWakingRules.FOLD_TICKS - 1.0D);
		double firstTick = FerricWakingRules.closed(1.0D);
		assertTrue(lastTick > firstTick * 3.0D, "the plates do not slam at the end");
		assertEquals(SympathyRules.majorDamage(20.0F), FerricWakingRules.crush(20.0F), 1.0E-6F);
	}

	@Test
	void theCuesCarryFacing() {
		for (int facing = 0; facing < 6; facing++) {
			assertEquals(facing, FerricWakingRules.facingOf(FerricWakingRules.facingCue(facing)));
			assertFalse(FerricWakingRules.touchCue(FerricWakingRules.facingCue(facing)));
		}
		assertTrue(FerricWakingRules.touchCue(FerricWakingRules.TOUCH_CUE));
	}
}

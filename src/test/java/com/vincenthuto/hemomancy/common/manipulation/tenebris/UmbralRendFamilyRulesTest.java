package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Tenebris): the Rend family's gestures. The quick window is every family's. */
class UmbralRendFamilyRulesTest {
	private static final int QUICK = MovesetTuning.DEFAULT.quickReleaseTicks();

	@Test
	void insideTheQuickWindowTheReleaseIsTheRend() {
		for (int ticks = 0; ticks < QUICK; ticks++) {
			assertEquals(UmbralRendFamilyRules.Phase.QUICK, UmbralRendFamilyRules.phase(ticks, true));
			assertEquals(UmbralRendFamilyRules.Release.REND, UmbralRendFamilyRules.release(ticks, true, 0));
		}
	}

	@Test
	void theSeamStitchesOneBodyEverySixTicksUpToSix() {
		assertEquals(6, UmbralRendFamilyRules.SEAM_TICKS);
		assertEquals(6, UmbralRendFamilyRules.MAX_SEAMED);
		assertEquals(UmbralRendFamilyRules.Phase.SEAM, UmbralRendFamilyRules.phase(QUICK, true));
		assertEquals(UmbralRendFamilyRules.Phase.SEAM, UmbralRendFamilyRules.phase(UmbralRendFamilyRules.WELL_FROM - 1, true));
		assertTrue(UmbralRendFamilyRules.stitchDue(QUICK, 0, true), "the seam's first tick stitches");
		assertFalse(UmbralRendFamilyRules.stitchDue(QUICK + 1, 1, true));
		assertTrue(UmbralRendFamilyRules.stitchDue(QUICK + UmbralRendFamilyRules.SEAM_TICKS, 1, true));
		assertFalse(UmbralRendFamilyRules.stitchDue(QUICK + UmbralRendFamilyRules.SEAM_TICKS, 6, false), "six at most");
		assertFalse(UmbralRendFamilyRules.stitchDue(QUICK - 1, 0, true), "nothing inside the quick window");
	}

	@Test
	void aSeamedReleaseIsTheRendHarderOnTheStitched() {
		assertEquals(UmbralRendFamilyRules.Release.SEAMED_REND, UmbralRendFamilyRules.release(QUICK + 2, true, 1));
		assertEquals(UmbralRendFamilyRules.Release.REND, UmbralRendFamilyRules.release(QUICK + 2, true, 0),
				"a seam that stitched nothing is the plain Rend");
		assertEquals(2.0F, UmbralRendFamilyRules.SEAM_BONUS, 1.0E-6F);
		assertEquals(160, UmbralRendFamilyRules.SEAM_BLOOD_LOSS_TICKS);
	}

	@Test
	void fromFortyTheWellsChargeTakesOverWhenItAnswers() {
		assertEquals(UmbralRendFamilyRules.Phase.WELL, UmbralRendFamilyRules.phase(40, true));
		assertFalse(UmbralRendFamilyRules.stitchDue(42, 1, true), "the stitches are let go");
		assertEquals(UmbralRendFamilyRules.Release.WELL_PARTIAL, UmbralRendFamilyRules.release(40, true, 3));
		assertEquals(UmbralRendFamilyRules.Release.WELL_PARTIAL, UmbralRendFamilyRules.release(79, true, 3));
		assertEquals(UmbralRendFamilyRules.Release.WELL_FULL, UmbralRendFamilyRules.release(80, true, 0));
		assertEquals(UmbralRendFamilyRules.Release.WELL_FULL, UmbralRendFamilyRules.release(200, true, 0));
		assertEquals(40, UmbralRendFamilyRules.wellCharge(40));
		assertEquals(80, UmbralRendFamilyRules.wellCharge(200), "the Well's charge stops at full");
		assertEquals(0.0D, UmbralRendFamilyRules.wellProgress(40), 1.0E-9D);
		assertEquals(1.0D, UmbralRendFamilyRules.wellProgress(80), 1.0E-9D);
	}

	@Test
	void withoutTheWellEveryReleaseIsTheRendAndNoneFizzles() {
		for (int ticks = 0; ticks <= 200; ticks++) {
			UmbralRendFamilyRules.Release release = UmbralRendFamilyRules.release(ticks, false, ticks >= QUICK ? 1 : 0);
			assertNotEquals(UmbralRendFamilyRules.Release.WELL_PARTIAL, release, "tick " + ticks);
			assertNotEquals(UmbralRendFamilyRules.Release.WELL_FULL, release, "tick " + ticks);
			assertNotEquals(UmbralRendFamilyRules.Phase.WELL, UmbralRendFamilyRules.phase(ticks, false), "tick " + ticks);
		}
	}

	@Test
	void theWellsChargeWalksSlowerThanTheSeam() {
		assertEquals(UmbralRendFamilyRules.SEAM_PACE, UmbralRendFamilyRules.pace(10, true), 1.0E-9D);
		assertEquals(UmbralRendFamilyRules.WELL_PACE, UmbralRendFamilyRules.pace(50, true), 1.0E-9D);
		assertEquals(UmbralRendFamilyRules.SEAM_PACE, UmbralRendFamilyRules.pace(50, false), 1.0E-9D);
		assertTrue(UmbralRendFamilyRules.WELL_PACE < UmbralRendFamilyRules.SEAM_PACE);
	}
}

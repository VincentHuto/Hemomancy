package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Command's puppet strings (blood moveset, stage 3): four strings to shoulders and knees, emerge, snap, sprig, part. */
class MarionetteTetherRulesTest {
	@Test
	void fourStringsRunToTheShouldersAndKneesAndNoneToTheNape() {
		assertEquals(4, MarionetteTetherRules.STRINGS);
		int shoulders = 0, knees = 0, right = 0;
		for (int i = 0; i < MarionetteTetherRules.STRINGS; i++) {
			if (MarionetteTetherRules.shoulder(i)) shoulders++;
			else knees++;
			if (MarionetteTetherRules.rightEnd(i)) right++;
		}
		assertEquals(2, shoulders);
		assertEquals(2, knees);
		assertEquals(2, right, "two strings from each end of the bar");
		assertTrue(MarionetteTetherRules.SHOULDER_HEIGHT < 0.84D, "the shoulders sit below the nape");
		assertTrue(MarionetteTetherRules.KNEE_HEIGHT < MarionetteTetherRules.SHOULDER_HEIGHT);
	}

	@Test
	void theStringsEmergeFromTheBar() {
		assertEquals(0.0D, MarionetteTetherRules.emerge(0.0D), 1.0E-9D);
		assertEquals(0.5D, MarionetteTetherRules.emerge(MarionetteTetherRules.EMERGE_TICKS / 2.0D), 1.0E-9D);
		assertEquals(1.0D, MarionetteTetherRules.emerge(40.0D), 1.0E-9D);
	}

	@Test
	void anOrderSnapsTheStringsThatMoveTheLimbs() {
		// A walk to a face: both knees, no shoulders.
		assertFalse(MarionetteTetherRules.taut(MarionetteTetherRules.LEFT_SHOULDER, false, 1.0D));
		assertTrue(MarionetteTetherRules.taut(MarionetteTetherRules.LEFT_KNEE, false, 1.0D));
		assertTrue(MarionetteTetherRules.taut(MarionetteTetherRules.RIGHT_KNEE, false, -1.0D));
		// A strike at an enemy to the right: the right arm and the left leg.
		assertTrue(MarionetteTetherRules.taut(MarionetteTetherRules.RIGHT_SHOULDER, true, 0.5D));
		assertFalse(MarionetteTetherRules.taut(MarionetteTetherRules.LEFT_SHOULDER, true, 0.5D));
		assertTrue(MarionetteTetherRules.taut(MarionetteTetherRules.LEFT_KNEE, true, 0.5D));
		assertFalse(MarionetteTetherRules.taut(MarionetteTetherRules.RIGHT_KNEE, true, 0.5D));
		// The snap runs out over its phase, and the pulse runs bar to joint.
		assertEquals(1.0D, MarionetteTetherRules.snap(0.0D), 1.0E-9D);
		assertEquals(0.0D, MarionetteTetherRules.snap(MarionetteTetherRules.SNAP_TICKS), 1.0E-9D);
		assertEquals(0.0D, MarionetteTetherRules.pulse(0.0D), 1.0E-9D);
		assertEquals(-1.0D, MarionetteTetherRules.pulse(MarionetteTetherRules.SNAP_TICKS), 1.0E-9D);
		assertTrue(MarionetteTetherRules.sag(true, 1.0D) < MarionetteTetherRules.sag(true, 0.0D), "a snapped string goes taut");
		assertTrue(MarionetteTetherRules.sag(false, 1.0D) > MarionetteTetherRules.sag(false, 0.0D), "the others slacken");
	}

	@Test
	void theSprigFlaresAndWithersAndTheStringsPartFromTheBarFirst() {
		assertEquals(0.0F, MarionetteTetherRules.sprig(-1.0D));
		assertEquals(1.0F, MarionetteTetherRules.sprig(MarionetteTetherRules.SPRIG_FLARE_TICKS), 1.0E-6F);
		assertEquals(MarionetteTetherRules.SPRIG_REST, MarionetteTetherRules.sprig(MarionetteTetherRules.SNAP_TICKS), 1.0E-6F);
		assertEquals(0.0D, MarionetteTetherRules.partedFromBar(0.0D), 1.0E-9D);
		assertEquals(1.0D, MarionetteTetherRules.partedFromBar(1.0D), 1.0E-9D);
		assertTrue(MarionetteTetherRules.partedFromBar(0.3D) > 0.3D, "the bar end goes first");
	}
}

package com.vincenthuto.hemomancy.common.manipulation.moveset;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MovesetTuningTest {
	@AfterEach
	void restore() {
		MovesetTuning.set(null);
	}

	/** The spec's first values (2026-11-25): guard, rush, latch, the tendon's floor clearance and (stage 3) the quick window. */
	@Test
	void defaultsMatchTheSpec() {
		MovesetTuning tuning = MovesetTuning.DEFAULT;
		assertEquals(0.5D, tuning.guardBlockShare());
		assertEquals(4.0D, tuning.guardMlPerPoint());
		assertEquals(2.0D, tuning.guardUpkeepMlPerSecond());
		assertEquals(100.0D, tuning.guardArcDegrees());
		assertEquals(0.5D, tuning.guardPace());
		assertEquals(25.0D, tuning.rushMl());
		assertEquals(20, tuning.rushCooldownTicks());
		assertEquals(0.9D, tuning.rushImpulse());
		assertEquals(5, tuning.latchDelayTicks());
		assertTrue(tuning.rushOnPress());
		assertEquals(0.6D, tuning.tendonFloorClearance());
		assertEquals(6, tuning.quickReleaseTicks());
	}

	/** Stage 3's one quick-release window: a release in fewer ticks than the window is quick, for every family. */
	@Test
	void aQuickReleaseIsOneLetGoInsideTheWindow() {
		assertTrue(MovesetTuning.quickRelease(0));
		assertTrue(MovesetTuning.quickRelease(5));
		assertFalse(MovesetTuning.quickRelease(6));
		assertFalse(MovesetTuning.quickRelease(40));
		assertFalse(MovesetTuning.quickRelease(-1), "no hold is no quick release");
		MovesetTuning.set(new MovesetTuning(0.5, 4.0, 2.0, 100.0, 0.5, 25.0, 20, 0.9, 5, true, 0.6, 10));
		assertTrue(MovesetTuning.quickRelease(9), "the window follows the tuning");
		assertFalse(MovesetTuning.quickRelease(10));
		MovesetTuning.set(new MovesetTuning(0.5, 4.0, 2.0, 100.0, 0.5, 25.0, 20, 0.9, 5, true, 0.6, 0));
		assertTrue(MovesetTuning.quickRelease(0), "a window tuned to nothing still lets a same-tick release be quick");
		assertFalse(MovesetTuning.quickRelease(1));
	}

	@Test
	void setReplacesAndNullRestoresTheDefault() {
		MovesetTuning tuned = new MovesetTuning(0.6, 3.0, 1.0, 90.0, 0.4, 20.0, 15, 1.1, 6, false, 0.5, 8);
		MovesetTuning.set(tuned);
		assertSame(tuned, MovesetTuning.get());
		MovesetTuning.set(null);
		assertSame(MovesetTuning.DEFAULT, MovesetTuning.get());
	}
}

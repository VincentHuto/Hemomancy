package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Command, Hematic Rebuke's family heavy (blood moveset, stage 3): what each gesture does. */
class NerveCommandGesturesTest {
	private static final int WINDOW = MovesetTuning.DEFAULT.quickReleaseTicks();

	@Test
	void aReleaseInsideTheQuickWindowRebukes() {
		assertTrue(NerveCommandGestures.inWindow(0L));
		assertTrue(NerveCommandGestures.inWindow(WINDOW - 1L));
		assertFalse(NerveCommandGestures.inWindow(WINDOW));
		assertEquals(NerveCommandGestures.Release.REBUKE, NerveCommandGestures.release(true, false));
	}

	@Test
	void thePuppetIsTakenOnlyPastTheWindowWithMarionetteAndABodyItMayTake() {
		assertFalse(NerveCommandGestures.takesPuppet(WINDOW - 1L, true, true));
		assertTrue(NerveCommandGestures.takesPuppet(WINDOW, true, true));
		assertFalse(NerveCommandGestures.takesPuppet(40L, false, true), "Marionette not unlocked: any release Rebukes");
		assertFalse(NerveCommandGestures.takesPuppet(40L, true, false), "a body that cannot be a puppet waits");
		assertEquals(NerveCommandGestures.Release.LET_GO, NerveCommandGestures.release(true, true));
		assertEquals(NerveCommandGestures.Release.NOTHING, NerveCommandGestures.release(false, false));
	}

	@Test
	void marionettePaysFiftyForEveryTwentyTicksOfPuppetHoldNotPerOrder() {
		assertEquals(50.0D, NerveCommandGestures.MARIONETTE_ML, 1.0E-9D);
		assertTrue(NerveCommandGestures.marionetteDue(0L));
		assertFalse(NerveCommandGestures.marionetteDue(5L), "an order every five ticks pays nothing");
		assertTrue(NerveCommandGestures.marionetteDue(20L));
		assertEquals(2, NerveCommandGestures.marionettePayments(40L), "a forty-tick puppet hold pays twice: 100 mL");
		assertEquals(1, NerveCommandGestures.marionettePayments(20L));
		assertEquals(0, NerveCommandGestures.marionettePayments(0L));
	}

	@Test
	void theAccentBeforeAPuppetIsRefused() {
		assertFalse(NerveCommandGestures.accentTakes(false));
		assertTrue(NerveCommandGestures.accentTakes(true));
	}

	@Test
	void aPuppetsHitChargesItsVictimOneLevel() {
		assertEquals(1, NerveCommandGestures.PUPPET_CHARGE_LEVELS);
	}
}

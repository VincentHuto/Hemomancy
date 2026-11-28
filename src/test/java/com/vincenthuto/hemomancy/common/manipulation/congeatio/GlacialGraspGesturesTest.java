package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialGraspGestures.Gesture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Glacial Grasp family's gestures on one hold: the quick pulse, the hand, and the Sentence at full grip. */
class GlacialGraspGesturesTest {
	@Test
	void aReleaseInsideTheWindowIsThePulse() {
		assertEquals(Gesture.PULSE, GlacialGraspGestures.release(5, 5, false));
		assertEquals(Gesture.PULSE, GlacialGraspGestures.release(0, 0, false));
		assertFalse(GlacialGraspGestures.inWindow(6));
		assertFalse(GlacialGraspGestures.inWindow(-1), "a hold not on record is no quick release");
	}

	@Test
	void aReleaseShortOfFullGripOpensTheHand() {
		assertEquals(Gesture.OPEN, GlacialGraspGestures.release(79, 79, false));
		assertEquals(Gesture.OPEN, GlacialGraspGestures.release(30, 30, false));
	}

	@Test
	void aReleaseAtFullGripWithNoSqueezeIsTheSentence() {
		assertEquals(80, GlacialGraspGestures.fullGrip());
		assertEquals(Gesture.SENTENCE, GlacialGraspGestures.release(80, 80, false));
	}

	@Test
	void aSqueezedHandNeverPassesTheSentence() {
		assertEquals(Gesture.OPEN, GlacialGraspGestures.release(200, 200, true));
		assertEquals(Gesture.OPEN, GlacialGraspGestures.release(2, 2, true));
	}

	@Test
	void aHandOnASetBodyFormsAtOnceAndReachesTheSentenceSooner() {
		assertEquals(GlacialGraspRules.FORM_TICKS, GlacialGraspGestures.startGrip(true));
		assertEquals(0, GlacialGraspGestures.startGrip(false));
		int grip = GlacialGraspGestures.startGrip(true) + 60;
		assertEquals(Gesture.SENTENCE, GlacialGraspGestures.release(60, grip, false));
	}

	@Test
	void theHandActsOnlyOnceTheWindowHasPassed() {
		assertFalse(GlacialGraspGestures.acts(3));
		assertTrue(GlacialGraspGestures.acts(6));
		assertTrue(GlacialGraspGestures.acts(-1), "a bare fixture tick acts as the hand always has");
	}
}

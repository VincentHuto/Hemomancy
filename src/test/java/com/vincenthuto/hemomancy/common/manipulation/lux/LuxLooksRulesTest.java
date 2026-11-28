package com.vincenthuto.hemomancy.common.manipulation.lux;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

/** The timelines of Lux's moveset looks (blood moveset, stage 3) run their phases in the order the design gives. */
final class LuxLooksRulesTest {
	private static final double EPSILON = 1.0E-9D;

	@Test
	void theHeartbeatRestsBetweenSharpBeats() {
		double peak = 0.0D, rests = 0;
		for (int tick = 0; tick < 200; tick++) {
			double beat = LuxLooksRules.heartbeat(tick * 0.25D);
			assertTrue(beat >= 0.0D && beat <= 1.0D);
			peak = Math.max(peak, beat);
			if (beat < 0.01D) rests++;
		}
		assertTrue(peak > 0.95D, "a beat reaches full");
		assertTrue(rests > 80, "the heart rests most of the time: " + rests);
	}

	@Test
	void thePaneRaisesVeinsFirstThenSpreadsTheMembraneUp() {
		assertEquals(0.0D, LuxLooksRules.veins(0.0D), EPSILON);
		assertEquals(1.0D, LuxLooksRules.veins(1.5D), EPSILON);
		assertEquals(0.0D, LuxLooksRules.membrane(1.0D), EPSILON);
		assertTrue(LuxLooksRules.membrane(2.0D) > 0.0D && LuxLooksRules.membrane(2.0D) < 1.0D);
		assertEquals(1.0D, LuxLooksRules.membrane(SpecularPaneRules.RAISE_TICKS), EPSILON, "the membrane is whole by the raise's end");
	}

	@Test
	void aBlowFlaresForSixTicksAndTheRimOvershootsOnce() {
		assertEquals(1.0D, LuxLooksRules.glare(0.0D), EPSILON);
		assertEquals(0.0D, LuxLooksRules.glare(SpecularPaneRules.STRUCK_TICKS), EPSILON);
		assertEquals(0.0D, LuxLooksRules.glare(-1.0D), EPSILON, "no blow, no glare");
		assertTrue(LuxLooksRules.overshoot(1.0D) > 0.0D, "the rim swings out first");
		assertTrue(LuxLooksRules.overshoot(4.0D) < 0.0D, "then back past its line");
		assertEquals(0.0D, LuxLooksRules.overshoot(SpecularPaneRules.STRUCK_TICKS + 1.0D), EPSILON);
	}

	@Test
	void theLowerFraysOverFiveTicksAndTheSheenSpansTheFreshWindow() {
		assertEquals(0.0D, LuxLooksRules.lowered(0.0D), EPSILON);
		assertEquals(1.0D, LuxLooksRules.lowered(SpecularPaneRules.LOWER_TICKS), EPSILON);
		assertEquals(1.0D, LuxLooksRules.sheen(SpecularPaneRules.FRESH_TICKS), EPSILON, "the sheen reaches the tip as the pane stops being fresh");
	}

	@Test
	void aReturnRunsInThenOutThenFrays() {
		assertEquals(1.0D, LuxLooksRules.returnIn(LuxLooksRules.RETURN_IN_TICKS), EPSILON);
		assertEquals(0.0D, LuxLooksRules.returnOut(LuxLooksRules.RETURN_IN_TICKS), EPSILON, "the shot leaves only once it has arrived");
		assertEquals(1.0D, LuxLooksRules.returnOut(LuxLooksRules.RETURN_IN_TICKS + LuxLooksRules.RETURN_OUT_TICKS), EPSILON);
		assertEquals(0.0D, LuxLooksRules.returnFray(LuxLooksRules.RETURN_IN_TICKS + LuxLooksRules.RETURN_OUT_TICKS), EPSILON);
		assertEquals(1.0D, LuxLooksRules.returnFray(SpecularPaneRules.RETURN_CUE_TICKS), EPSILON, "frayed by the cue's end");
	}

	@Test
	void theGlideLeavesItsStreamsStaggeredAndEachLivesAStreamsLife() {
		double time = 37.3D;
		Set<Long> ages = new HashSet<>();
		for (int slot = 0; slot < LuxLooksRules.STREAMS; slot++) {
			double age = LuxLooksRules.streamAge(time, slot);
			assertTrue(age >= 0.0D && age < WakeGlideRules.STREAM_FADE_TICKS);
			ages.add(Math.round(age * 1000));
		}
		assertEquals(LuxLooksRules.STREAMS, ages.size(), "no two streams leave the soles together");
		double before = LuxLooksRules.streamAge(time, 0), later = LuxLooksRules.streamAge(time + 1.0D, 0);
		assertTrue(later > before || later < 1.0D, "a stream ages with the clock until it leaves again");
		assertTrue(LuxLooksRules.streamBirth(time + WakeGlideRules.STREAM_FADE_TICKS, 0) == LuxLooksRules.streamBirth(time, 0) + 1);
	}

	@Test
	void aCrownBloomsThenFadesByItsEnd() {
		assertEquals(1.0D, LuxLooksRules.crownBloom(LuxLooksRules.CROWN_BLOOM_TICKS), EPSILON);
		assertEquals(0.0D, LuxLooksRules.crownFade(LuxLooksRules.CROWN_BLOOM_TICKS), EPSILON);
		assertEquals(1.0D, LuxLooksRules.crownFade(WakeGlideRules.CROWN_TICKS), EPSILON);
	}

	@Test
	void thePrimedBeamNeverDimsBelowHalf() {
		for (int tick = 0; tick < 100; tick++) {
			double throb = LuxLooksRules.primedThrob(tick * 0.3D);
			assertTrue(throb >= 0.5D && throb <= 1.0D);
		}
	}
}

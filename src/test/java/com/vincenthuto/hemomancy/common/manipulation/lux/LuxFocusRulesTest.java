package com.vincenthuto.hemomancy.common.manipulation.lux;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lux's focus: the beam builds it to full, the glint and the pane stop short, a cold focus switches, heat waits then falls. */
class LuxFocusRulesTest {
	private static final double EPS = 1.0E-9D;

	@Test
	void theBeamBuildsToFullInFiftyTicksAndNoFurther() {
		double heat = 0.0D;
		for (int tick = 0; tick < LuxFocusRules.BEAM_FULL_TICKS; tick++) heat = LuxFocusRules.add(LuxFocusRules.Feed.BEAM, heat);
		assertEquals(1.0D, heat, EPS);
		assertTrue(LuxFocusRules.full(heat));
		assertEquals(1.0D, LuxFocusRules.add(LuxFocusRules.Feed.BEAM, heat), EPS, "heat climbed past full");
	}

	@Test
	void glintAndReturnFeedsStopAtTheCap() {
		double heat = 0.0D;
		for (int tap = 0; tap < 20; tap++) heat = LuxFocusRules.add(LuxFocusRules.Feed.GLINT, heat);
		assertEquals(LuxFocusRules.FEED_CAP, heat, EPS);
		assertFalse(LuxFocusRules.full(heat), "taps alone reached full heat");
		double returned = 0.0D;
		for (int hit = 0; hit < 10; hit++) returned = LuxFocusRules.add(LuxFocusRules.Feed.RETURN, returned);
		assertEquals(LuxFocusRules.FEED_CAP, returned, EPS);
		assertEquals(0.12D, LuxFocusRules.add(LuxFocusRules.Feed.GLINT, 0.0D), EPS);
		assertEquals(0.2D, LuxFocusRules.add(LuxFocusRules.Feed.RETURN, 0.0D), EPS);
	}

	@Test
	void onlyBeamTicksPassTheCap() {
		double heat = LuxFocusRules.FEED_CAP;
		assertEquals(heat, LuxFocusRules.add(LuxFocusRules.Feed.GLINT, heat), EPS);
		assertEquals(heat, LuxFocusRules.add(LuxFocusRules.Feed.RETURN, heat), EPS);
		assertTrue(LuxFocusRules.add(LuxFocusRules.Feed.BEAM, heat) > heat, "the beam did not pass the cap");
		assertEquals(0.9D, LuxFocusRules.add(LuxFocusRules.Feed.GLINT, 0.9D), EPS, "a glint cut heat the beam built");
	}

	@Test
	void sixLitTapsFromColdStopAtTheCap() {
		// The design says "seven lit taps"; at +0.12 a tap from 0, the sixth already meets the 0.7 cap (0.72 held to 0.7).
		double heat = 0.0D;
		for (int tap = 0; tap < 5; tap++) heat = LuxFocusRules.add(LuxFocusRules.Feed.GLINT, heat);
		assertTrue(heat < LuxFocusRules.FEED_CAP);
		heat = LuxFocusRules.add(LuxFocusRules.Feed.GLINT, heat);
		assertEquals(LuxFocusRules.FEED_CAP, heat, EPS);
	}

	@Test
	void aWarmFocusIgnoresAFeedElsewhereAndAColdOneSwitches() {
		LuxFocusRules.Fed ignored = LuxFocusRules.feed(LuxFocusRules.Feed.GLINT, false, 0.4D);
		assertFalse(ignored.landed());
		assertEquals(0.4D, ignored.heat(), EPS);
		LuxFocusRules.Fed taken = LuxFocusRules.feed(LuxFocusRules.Feed.GLINT, false, 0.05D);
		assertTrue(taken.landed());
		assertEquals(0.12D, taken.heat(), EPS, "a switched focus kept the old heat");
		LuxFocusRules.Fed onFocus = LuxFocusRules.feed(LuxFocusRules.Feed.RETURN, true, 0.4D);
		assertTrue(onFocus.landed());
		assertEquals(0.6D, onFocus.heat(), EPS);
	}

	@Test
	void aMeleeTakeStartsAtItsOwnHeat() {
		assertEquals(0.35D, LuxFocusRules.MELEE_TAKE, EPS);
		assertTrue(LuxFocusRules.MELEE_TAKE < LuxFocusRules.FEED_CAP);
	}

	@Test
	void heatWaitsTwentyTicksThenFallsTwiceAsFastAsTheBeamBuilds() {
		assertEquals(0.8D, LuxFocusRules.decayed(0.8D, 0L), EPS);
		assertEquals(0.8D, LuxFocusRules.decayed(0.8D, LuxFocusRules.AFTERGLOW_TICKS), EPS);
		assertEquals(0.8D - 2.0D / 50.0D, LuxFocusRules.decayed(0.8D, LuxFocusRules.AFTERGLOW_TICKS + 1L), EPS);
		assertEquals(0.0D, LuxFocusRules.decayed(1.0D, LuxFocusRules.AFTERGLOW_TICKS + 25L), EPS);
		assertEquals(0.0D, LuxFocusRules.decayed(1.0D, 1_000L), EPS, "heat fell below nothing");
	}

	@Test
	void coldIsUnderATenth() {
		assertTrue(LuxFocusRules.cold(0.09D));
		assertFalse(LuxFocusRules.cold(0.1D));
	}
}

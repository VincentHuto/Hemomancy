package com.vincenthuto.hemomancy.client.render.gauge;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralRules;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper.*;
import static org.junit.jupiter.api.Assertions.*;

class CrasisDialTest {
	private static final float EPS = 1.0E-3F;
	private static final float[] EMPTY = new float[EnumBloodTemper.values().length];
	private static final float[] CAPS = filled(40.0F);

	@Test
	void normalizesToTheLargestShareWithAFloor() {
		float[] shares = {0, 60, 5, 30, 0, 0, 5, 0};
		CrasisDial dial = dial(shares, EMPTY);
		assertTrue(dial.lit());
		assertFalse(dial.slack());
		assertArrayEquals(new float[]{0.2F, 1, 0.2F, 0.5F, 0.2F, 0.2F, 0.2F, 0.2F}, dial.spokes(), EPS);
		assertEquals(CrasisDial.Tone.CRISIS, dial.tone());
	}

	@Test
	void equalSharesMakeAPaleRegularOctagon() {
		CrasisDial dial = dial(filled(12.5F), EMPTY);
		assertArrayEquals(filled(1.0F), dial.spokes(), EPS);
		assertEquals(CrasisDial.Tone.PALE, dial.tone());
	}

	@Test
	void noGrowthMakesEvenFloorSpokes() {
		assertArrayEquals(filled(0.2F), dial(EMPTY, EMPTY).spokes(), EPS);
	}

	@Test
	void leaningTakesTheLeadingHumorsColor() {
		float[] shares = {30, 0, 0, 0, 70, 0, 0, 0};
		CrasisDial dial = dial(shares, EMPTY);
		assertEquals(CrasisDial.Tone.LEANING, dial.tone());
		assertEquals(MORTEM, dial.leading());
	}

	@Test
	void belowThirdDegreeKeepsThePoolDotsOnASlackProfile() {
		float[] shares = {0, 100, 0, 0, 0, 0, 0, 0};
		CrasisDial dial = CrasisDial.of(HumoralRules.read(shares, EMPTY).unsettled(), shares, CAPS, CAPS, true);
		assertTrue(dial.slack());
		assertTrue(dial.showDots());
		assertArrayEquals(filled(0.2F), dial.spokes(), EPS);
		assertEquals(4, dial.wells()[FLAMMEUS.ordinal()]);
	}

	@Test
	void poolsHaveFiveLevelsIncludingEmpty() {
		float[] pools = {0, 10, 20, 30, 40, -1, 50, 0};
		assertArrayEquals(new int[]{0, 1, 2, 3, 4, 0, 4, 0}, dial(EMPTY, pools).wells());
	}

	@Test
	void inactiveBloodIsDark() {
		assertFalse(CrasisDial.of(HumoralRules.read(EMPTY, EMPTY), EMPTY, EMPTY, CAPS, false).lit());
	}

	@Test
	void anotherPlayersGaugeHasNoPoolDots() {
		CrasisDial idle = CrasisDial.idle();
		assertTrue(idle.lit());
		assertTrue(idle.slack());
		assertFalse(idle.showDots());
		assertArrayEquals(filled(0.2F), idle.spokes(), EPS);
	}

	@Test
	void flarePinsTheCueSchoolsAndEmptiesTheDots() {
		float[] shares = {0, 60, 0, 30, 10, 0, 0, 0};
		CrasisDial flared = dial(shares, CAPS).flared(List.of(FLAMMEUS, FERRIC, LUX));
		assertArrayEquals(new float[]{0.2F, 1, 0.2F, 1, 0.2F, 0.2F, 1, 0.2F}, flared.spokes(), EPS);
		assertArrayEquals(new int[shares.length], flared.wells());
		assertEquals(CrasisDial.Tone.CRISIS, flared.tone());
		assertFalse(flared.slack());
		assertFalse(CrasisDial.idle().flared(List.of(FLAMMEUS, FERRIC, LUX)).showDots());
	}

	@Test
	void profileEasesBetweenReadings() {
		var easing = new CrasisDial.Easing();
		CrasisDial even = dial(filled(12.5F), EMPTY);
		CrasisDial hot = dial(new float[]{0, 100, 0, 0, 0, 0, 0, 0}, EMPTY);
		easing.sample(even, 0, false);
		assertArrayEquals(even.spokes(), easing.sample(hot, 1, false).spokes(), EPS);
		assertEquals(0.6F, easing.sample(hot, 3, false).spokes()[DUCTILIS.ordinal()], EPS);
		assertArrayEquals(hot.spokes(), easing.sample(hot, 5, false).spokes(), EPS);
	}

	private static CrasisDial dial(float[] shares, float[] pools) {
		return CrasisDial.of(HumoralRules.read(shares, EMPTY), shares, pools, CAPS, true);
	}

	private static float[] filled(float value) {
		float[] values = new float[EnumBloodTemper.values().length];
		Arrays.fill(values, value);
		return values;
	}
}

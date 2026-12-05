package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading.Band;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading.Humor;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading.Quality;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The humoral compass: where grown alignment lands, which band it falls in, and what the body is called. */
class HumoralRulesTest {
	private static final float EPS = 1.0E-3F;

	/** Each Temper's contrary sits straight across the compass (2026-12-04, the Crasis Lens's seeding rule). */
	@Test
	void eachTemperHasItsContraryAcrossTheCompass() {
		assertEquals(CONGEATIO, HumoralRules.opposite(FLAMMEUS));
		assertEquals(FLAMMEUS, HumoralRules.opposite(CONGEATIO));
		assertEquals(MORTEM, HumoralRules.opposite(ANIMUS));
		assertEquals(FERRIC, HumoralRules.opposite(DUCTILIS));
		assertEquals(LUX, HumoralRules.opposite(TENEBRIS));
		for (EnumBloodTemper temper : EnumBloodTemper.values()) {
			assertEquals(temper, HumoralRules.opposite(HumoralRules.opposite(temper)), "the contrary of a contrary");
		}
	}

	@Test
	void opposedPairAndEvenSpreadReadZero() {
		HumoralReading pair = reading(FLAMMEUS, 100, CONGEATIO, 100);
		assertEquals(0.0F, pair.imbalance(), EPS);
		assertNull(pair.humor(), "a centred body has no direction to name");
		float[] even = new float[EnumBloodTemper.values().length];
		java.util.Arrays.fill(even, 50.0F);
		assertEquals(0.0F, HumoralRules.read(even, new float[even.length]).imbalance(), EPS);
	}

	@Test
	void oneSchoolReadsOne() {
		HumoralReading reading = reading(FLAMMEUS, 100);
		assertEquals(1.0F, reading.imbalance(), EPS);
		assertEquals(Humor.CALIDUM, reading.humor());
		assertNull(reading.running());
		assertEquals(Band.DYSKRASIA, reading.band());
		assertEquals(1.0F, reading.crisis(), EPS);
	}

	@Test
	void referenceReadings() {
		HumoralReading hotDry = reading(FLAMMEUS, 100, LUX, 100);
		assertEquals(0.924F, hotDry.imbalance(), EPS);
		assertEquals(Humor.CHOLERIC, hotDry.humor());
		assertEquals(Quality.HOT, hotDry.running());
		assertEquals(0.707F, reading(FLAMMEUS, 100, FERRIC, 100).imbalance(), EPS);
	}

	@Test
	void saintsLandOnePerQuadrant() {
		HumoralReading hemorath = reading(ANIMUS, 100, FERRIC, 50);
		assertEquals(0.471F, hemorath.x(), EPS);
		assertEquals(0.138F, hemorath.y(), EPS);
		assertEquals(0.491F, hemorath.imbalance(), EPS);
		assertEquals(Humor.SANGUINE, hemorath.humor());
		assertEquals(Quality.HOT, hemorath.running());
		assertEquals(Band.LEANING, hemorath.band());

		HumoralReading seraphae = reading(LUX, 100, DUCTILIS, 50);
		assertEquals(0.471F, seraphae.x(), EPS);
		assertEquals(-0.138F, seraphae.y(), EPS);
		assertEquals(Humor.CHOLERIC, seraphae.humor());
		assertEquals(Quality.HOT, seraphae.running());

		HumoralReading putriciel = reading(MORTEM, 100, FLAMMEUS, 50);
		assertEquals(-0.138F, putriciel.x(), EPS);
		assertEquals(-0.471F, putriciel.y(), EPS);
		assertEquals(Humor.MELANCHOLIC, putriciel.humor());
		assertEquals(Quality.DRY, putriciel.running());

		HumoralReading velorum = reading(CONGEATIO, 100, TENEBRIS, 50);
		assertEquals(-0.902F, velorum.x(), EPS);
		assertEquals(0.236F, velorum.y(), EPS);
		assertEquals(0.933F, velorum.imbalance(), EPS);
		assertEquals(Humor.PHLEGMATIC, velorum.humor());
		assertEquals(Quality.COLD, velorum.running());
		assertEquals(Band.DYSKRASIA, velorum.band());
	}

	@Test
	void bandStrengthsAtTheirEdges() {
		assertEquals(1.0F, atRadius(0.15F).coction(), EPS);
		assertEquals(0.5F, atRadius(0.25F).coction(), EPS);
		HumoralReading leaningEdge = atRadius(0.35F);
		assertEquals(0.0F, leaningEdge.coction(), EPS);
		assertEquals(Band.LEANING, leaningEdge.band());
		assertEquals(0.0F, atRadius(0.55F).crisis(), EPS);
		assertEquals(0.5F, atRadius(0.70F).crisis(), EPS);
		assertEquals(1.0F, atRadius(0.85F).crisis(), EPS);
		assertEquals(1.0F, atRadius(1.0F).crisis(), EPS);
	}

	@Test
	void maturityScalesEffects() {
		HumoralReading young = reading(FLAMMEUS, 50);
		assertEquals(0.5F, young.maturity(), EPS);
		assertEquals(0.5F, young.crisis(), EPS);
		assertEquals(0.5F, reading(FLAMMEUS, 25, CONGEATIO, 25).coction(), EPS);
	}

	@Test
	void scarPullTipsTheBalance() {
		float[] grown = grown(FLAMMEUS, 80, CONGEATIO, 80);
		float[] scar = grown(FLAMMEUS, 3);
		assertEquals(0.130F, HumoralRules.read(grown, scar).imbalance(), EPS);
	}

	@Test
	void dominantSchoolsAreTheThreeNearest() {
		float[] grown = grown(LUX, 130, FLAMMEUS, 60, FERRIC, 55, ANIMUS, 2, DUCTILIS, 2, MORTEM, 2, CONGEATIO, 2,
				TENEBRIS, 2);
		HumoralReading reading = HumoralRules.read(grown, new float[grown.length]);
		assertEquals(Set.of(LUX, FLAMMEUS, FERRIC), Set.copyOf(reading.dominant()));
		assertEquals(Humor.CHOLERIC, reading.humor());
		assertNull(reading.running());
		assertEquals(0.810F, reading.imbalance(), EPS);
		assertTrue(reading.dominates(LUX));
		assertFalse(reading.dominates(CONGEATIO));
		assertFalse(reading.dominates(null), "a charge with no school is never dominant");
	}

	@Test
	void nameRuleEdges() {
		HumoralReading nearAxis = atAngle(1.0D);
		assertEquals(Humor.CALIDUM, nearAxis.humor(), "within two degrees of an axis is the quality alone");
		assertNull(nearAxis.running());
		HumoralReading nearDiagonal = atAngle(45.0D - 14.0D);
		assertEquals(Humor.SANGUINE, nearDiagonal.humor());
		assertNull(nearDiagonal.running(), "within fifteen degrees of the diagonal is the humor alone");
		HumoralReading offDiagonal = atAngle(45.0D - 16.0D);
		assertEquals(Humor.SANGUINE, offDiagonal.humor());
		assertEquals(Quality.HOT, offDiagonal.running());
	}

	@Test
	void negativeAndEmptyAlignmentAreSafe() {
		float[] none = new float[EnumBloodTemper.values().length];
		HumoralReading empty = HumoralRules.read(none, none);
		assertEquals(0.0F, empty.imbalance(), EPS);
		assertEquals(0.0F, empty.maturity(), EPS);
		assertNull(empty.humor());
		assertFalse(Float.isNaN(empty.x()) || Float.isNaN(empty.y()) || Float.isNaN(empty.angle()));

		HumoralReading shed = reading(FLAMMEUS, -40, CONGEATIO, 60);
		assertEquals(1.0F, shed.imbalance(), EPS, "a negative school weighs nothing");
		assertEquals(Humor.FRIGIDUM, shed.humor());
		assertEquals(0.6F, shed.maturity(), EPS);
	}

	@Test
	void scalesAndFloors() {
		assertEquals(1.5F, HumoralRules.fillScale(1.0F), EPS);
		assertEquals(1.25F, HumoralRules.burnScale(1.0F), EPS);
		assertEquals(1.3F, HumoralRules.surge(1.0F), EPS);
		assertEquals(20.0F, HumoralRules.coctionFloor(80.0F, 1.0F), EPS);
		assertEquals(0.75F, HumoralRules.stateCut(1.0F), EPS);

		HumoralReading settled = reading(FLAMMEUS, 25, CONGEATIO, 25);
		HumoralReading unsettled = settled.unsettled();
		assertTrue(settled.settled());
		assertFalse(unsettled.settled());
		assertEquals(0.0F, unsettled.coction(), EPS);
		assertEquals(0.0F, reading(FLAMMEUS, 100).unsettled().crisis(), EPS);
		assertEquals(settled.x(), unsettled.x(), EPS);
		assertEquals(settled.y(), unsettled.y(), EPS);
		assertEquals(settled.humor(), unsettled.humor());
	}

	/** Flammeus and Congeatio weighted to land at {@code r} on the hot side, at full maturity. */
	private static HumoralReading atRadius(float r) {
		return reading(FLAMMEUS, 100.0F * (1.0F + r), CONGEATIO, 100.0F * (1.0F - r));
	}

	/** Flammeus and Ductilis weighted so the point lies at {@code degrees} above the hot axis. */
	private static HumoralReading atAngle(double degrees) {
		return reading(FLAMMEUS, 1000.0F, DUCTILIS, (float) (1000.0D * Math.tan(Math.toRadians(degrees))));
	}

	private static HumoralReading reading(Object... pairs) {
		float[] grown = grown(pairs);
		return HumoralRules.read(grown, new float[grown.length]);
	}

	private static float[] grown(Object... pairs) {
		float[] values = new float[EnumBloodTemper.values().length];
		for (int i = 0; i < pairs.length; i += 2) {
			values[((EnumBloodTemper) pairs[i]).ordinal()] = ((Number) pairs[i + 1]).floatValue();
		}
		return values;
	}
}

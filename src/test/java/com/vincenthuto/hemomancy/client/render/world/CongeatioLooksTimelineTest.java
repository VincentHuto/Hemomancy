package com.vincenthuto.hemomancy.client.render.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The timelines of Congeatio's three new looks (blood moveset, stage 3): the flurry, the course and the Bloom. */
final class CongeatioLooksTimelineTest {
	private static final double EPSILON = 1e-9;

	@Test
	void theFlurryLoosensFromAKnotToABlockApartByItsBurst() {
		assertEquals(RimeFlurryTimeline.KNOT, RimeFlurryTimeline.spread(0), EPSILON);
		assertEquals(RimeFlurryTimeline.LOOSE, RimeFlurryTimeline.spread(RimeFlurryTimeline.FLIGHT_TICKS), EPSILON);
		assertTrue(RimeFlurryTimeline.spread(2) > RimeFlurryTimeline.spread(1));
		assertTrue(RimeFlurryTimeline.flecks(RimeFlurryTimeline.FLIGHT_TICKS) > RimeFlurryTimeline.flecks(0),
				"the flecks thicken toward the burst");
	}

	@Test
	void firstPersonDrawsTheShardsFromTheSecondTickOfFlight() {
		assertFalse(RimeFlurryTimeline.firstPersonShows(0.5));
		assertTrue(RimeFlurryTimeline.firstPersonShows(1.0));
	}

	@Test
	void theBurstCracksWithAnOvershootThenFallsAndFlakes() {
		assertEquals(0, RimeFlurryTimeline.crack(0), EPSILON);
		assertTrue(RimeFlurryTimeline.crack(1) > 1, "the spray overshoots as it cracks open");
		assertEquals(1, RimeFlurryTimeline.crack(RimeFlurryTimeline.CRACK_END), EPSILON);
		assertEquals(0, RimeFlurryTimeline.fall(RimeFlurryTimeline.CRACK_END), EPSILON);
		assertEquals(1, RimeFlurryTimeline.fall(RimeFlurryTimeline.SETTLE_END), EPSILON);
		assertEquals(0, RimeFlurryTimeline.whiten(RimeFlurryTimeline.SETTLE_END), EPSILON);
		assertEquals(1, RimeFlurryTimeline.whiten(RimeFlurryTimeline.FLAKE_END), EPSILON);
		assertEquals(0, RimeFlurryTimeline.platePresence(RimeFlurryTimeline.FLAKE_END), EPSILON);
	}

	@Test
	void theCrustFrostsInFromItsEdgeTowardItsCentre() {
		double age = RimeFlurryTimeline.CRACK_END + 1.5;
		assertTrue(RimeFlurryTimeline.plate(age, 0) > RimeFlurryTimeline.plate(age, 1));
		assertTrue(RimeFlurryTimeline.plate(age, 1) >= RimeFlurryTimeline.plate(age, 2));
		assertEquals(1, RimeFlurryTimeline.plate(RimeFlurryTimeline.SETTLE_END + 1, 2), EPSILON);
	}

	@Test
	void theCourseBloomsGlidesAndFraysForEightTicks() {
		assertEquals(0, GlacialCourseTimeline.bloom(0), EPSILON);
		assertEquals(1, GlacialCourseTimeline.bloom(GlacialCourseTimeline.BLOOM_END), EPSILON);
		assertEquals(0, GlacialCourseTimeline.fray(-1), EPSILON);
		assertEquals(0.5, GlacialCourseTimeline.fray(4), EPSILON);
		assertEquals(1, GlacialCourseTimeline.fray(GlacialCourseTimeline.FRAY_TICKS), EPSILON);
		assertEquals(1, GlacialCourseTimeline.trackWidth(11, 12), EPSILON);
		assertTrue(GlacialCourseTimeline.trackWidth(0, 12) < 1, "the oldest end of the track is the thinnest");
	}

	@Test
	void theKickOffFlaresWithAnOvershootAndIsGoneByItsTenthTick() {
		assertEquals(0, GlacialCourseTimeline.kick(-1), EPSILON);
		assertTrue(GlacialCourseTimeline.kick(1.5) > 1);
		assertEquals(0, GlacialCourseTimeline.kick(GlacialCourseTimeline.KICK_TICKS), EPSILON);
	}

	@Test
	void theBloomCracksEruptsTwoSparsALevelAndFallsAway() {
		assertEquals(2, CrystallineBloomTimeline.spars(1));
		assertEquals(2, CrystallineBloomTimeline.spars(0), "a spent body shows one level's spars at least");
		assertEquals(CrystallineBloomTimeline.MOST_SPARS, CrystallineBloomTimeline.spars(5));
		assertEquals(1, CrystallineBloomTimeline.cracks(CrystallineBloomTimeline.CRACK_END), EPSILON);
		assertEquals(0, CrystallineBloomTimeline.erupt(CrystallineBloomTimeline.CRACK_END), EPSILON);
		assertTrue(CrystallineBloomTimeline.erupt(6) > 1, "the spars overshoot as they erupt");
		assertEquals(0, CrystallineBloomTimeline.fall(CrystallineBloomTimeline.HOLD_END), EPSILON);
		assertEquals(1, CrystallineBloomTimeline.fall(CrystallineBloomTimeline.FALL_END), EPSILON);
		assertEquals(0, CrystallineBloomTimeline.presence(CrystallineBloomTimeline.FALL_END), EPSILON);
	}
}

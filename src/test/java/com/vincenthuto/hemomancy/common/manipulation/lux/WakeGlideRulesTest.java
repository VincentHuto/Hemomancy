package com.vincenthuto.hemomancy.common.manipulation.lux;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Wake glide: when it may take the hold, the clamp, the pull-up's trade, the cruise cap and the stoop. */
class WakeGlideRulesTest {
	private static final double EPS = 1.0E-9D;
	private static final Vec3 LEVEL = new Vec3(0.0D, 0.0D, 1.0D);
	private static final Vec3 UP = new Vec3(0.0D, Math.sin(Math.toRadians(30.0D)), Math.cos(Math.toRadians(30.0D)));
	private static final Vec3 DOWN = new Vec3(0.0D, -Math.sin(Math.toRadians(60.0D)), Math.cos(Math.toRadians(60.0D)));

	@Test
	void theClaimWantsTheAirAndNothingElseForTheKey() {
		assertTrue(WakeGlideRules.claims(true, false, false, false, -0.3D, false, true));
		assertFalse(WakeGlideRules.claims(false, false, false, false, -0.3D, false, true), "it claimed on the ground");
		assertFalse(WakeGlideRules.claims(true, true, false, false, -0.3D, false, true), "it claimed in water");
		assertFalse(WakeGlideRules.claims(true, false, false, false, 0.3D, false, true), "it claimed rising fast");
		assertTrue(WakeGlideRules.claims(true, false, false, false, 0.2D, false, true), "it refused near a jump's top");
		assertFalse(WakeGlideRules.claims(true, false, false, false, -0.3D, false, false), "it took the key from the plain latch");
		assertFalse(WakeGlideRules.claims(true, false, true, false, -0.3D, false, true), "it claimed on elytra");
		assertFalse(WakeGlideRules.claims(true, false, false, true, -0.3D, false, true), "it claimed in creative flight");
		assertFalse(WakeGlideRules.claims(true, false, false, false, -0.3D, true, true), "it claimed while the channel ran");
	}

	@Test
	void theFallIsClampedAfterGravity() {
		Vec3 v = Vec3.ZERO;
		for (int tick = 0; tick < 40; tick++) {
			v = WakeGlideRules.step(WakeGlideRules.drag(v), LEVEL);
			assertTrue(v.y >= WakeGlideRules.FALL_CLAMP - EPS, "the glide fell faster than the clamp: " + v.y);
		}
		assertEquals(WakeGlideRules.FALL_CLAMP, v.y, EPS);
	}

	@Test
	void levelCruiseNeverPassesTheCap() {
		Vec3 v = Vec3.ZERO;
		for (int tick = 0; tick < 200; tick++) {
			v = WakeGlideRules.step(WakeGlideRules.drag(v), LEVEL);
			assertTrue(v.horizontalDistance() <= WakeGlideRules.CRUISE_CAP + EPS, "cruise passed the cap: " + v.horizontalDistance());
		}
		assertTrue(v.horizontalDistance() > 0.3D, "the thrust carried the glide nowhere");
	}

	@Test
	void aPullUpFromOneLiftsUntilPointSixAndThenStops() {
		Vec3 v = new Vec3(0.0D, 0.0D, 1.0D);
		int lifts = 0;
		for (int tick = 0; tick < 20; tick++) {
			Vec3 next = WakeGlideRules.step(v, UP);
			if (next.y > v.y) lifts++;
			assertTrue(next.horizontalDistance() <= v.horizontalDistance() + EPS, "a pull-up added speed");
			v = new Vec3(next.x, 0.0D, next.z);
		}
		assertEquals(5, lifts, "the pull-up did not lift from 1.0 down to 0.6");
		assertTrue(v.horizontalDistance() <= WakeGlideRules.PULL_UP_MIN_SPEED + EPS);
		Vec3 slow = WakeGlideRules.step(new Vec3(0.0D, -0.05D, 0.5D), UP);
		assertEquals(0.5D, slow.horizontalDistance(), EPS, "a slow pull-up thrust");
	}

	@Test
	void aHeldPullUpGainsNoNetHeight() {
		Vec3 v = new Vec3(0.0D, 0.0D, 1.0D);
		double height = 0.0D;
		for (int tick = 0; tick < 100; tick++) {
			v = WakeGlideRules.step(WakeGlideRules.drag(v), UP);
			height += v.y;
		}
		assertTrue(height < 0.0D, "a held pull-up climbed: " + height);
		assertEquals(WakeGlideRules.FALL_CLAMP, v.y, EPS);
	}

	@Test
	void theStoopOnlyAppliesWhileFallingFast() {
		Vec3 slowFall = new Vec3(0.0D, -0.1D, 0.5D);
		assertFalse(WakeGlideRules.stooping(slowFall, DOWN));
		assertEquals(WakeGlideRules.FALL_CLAMP, WakeGlideRules.step(new Vec3(0.0D, -0.15D, 0.5D), DOWN).y, EPS);
		Vec3 fastFall = new Vec3(0.0D, -0.5D, 0.5D);
		assertTrue(WakeGlideRules.stooping(fastFall, DOWN));
		assertEquals(-0.5D, WakeGlideRules.step(fastFall, DOWN).y, EPS, "the stoop clamped a fall under its own clamp");
		assertEquals(WakeGlideRules.STOOP_CLAMP, WakeGlideRules.step(new Vec3(0.0D, -0.9D, 0.5D), DOWN).y, EPS);
		Vec3 fast = WakeGlideRules.step(new Vec3(0.0D, -0.5D, 0.97D), DOWN);
		assertTrue(fast.horizontalDistance() <= WakeGlideRules.STOOP_CAP + EPS && fast.horizontalDistance() > WakeGlideRules.CRUISE_CAP);
		assertFalse(WakeGlideRules.stooping(fastFall, LEVEL), "a level look stooped");
	}

	@Test
	void thePoseFollowsTheLook() {
		assertEquals(WakeGlideRules.Pose.PULL_UP, WakeGlideRules.pose(Vec3.ZERO, UP));
		assertEquals(WakeGlideRules.Pose.CRUISE, WakeGlideRules.pose(new Vec3(0.0D, -0.1D, 0.5D), DOWN));
		assertEquals(WakeGlideRules.Pose.STOOP, WakeGlideRules.pose(new Vec3(0.0D, -0.5D, 0.5D), DOWN));
	}

	@Test
	void pulsesFallEveryTenTicksFromTheLatch() {
		assertTrue(WakeGlideRules.pulseDue(0));
		assertFalse(WakeGlideRules.pulseDue(9));
		assertTrue(WakeGlideRules.pulseDue(10));
		assertTrue(WakeGlideRules.overruns(-0.5D, WakeGlideRules.FALL_CLAMP));
		assertFalse(WakeGlideRules.overruns(-0.1D, WakeGlideRules.FALL_CLAMP));
	}
}

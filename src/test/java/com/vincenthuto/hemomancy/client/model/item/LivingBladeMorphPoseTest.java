package com.vincenthuto.hemomancy.client.model.item;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LivingBladeMorphPoseTest {
	private static final float EPS = 0.02F;
	private static final float SETTLED = Float.POSITIVE_INFINITY;

	@Test
	void aRecurveStartsInTheOldFormAndLandsInTheNew() {
		for (boolean untamed : new boolean[]{true, false}) {
			LivingBladeMorphPose start = new LivingBladeMorphPose().sample(untamed, 0.0F, 0.0);
			assertArrayEquals(rest(!untamed).bend, start.bend, EPS);
			assertArrayEquals(rest(!untamed).twist, start.twist, EPS);
			assertShows(start, !untamed);
			assertEquals(untamed ? 0.0F : 1.0F, start.grow, EPS);

			LivingBladeMorphPose landed = new LivingBladeMorphPose()
					.sample(untamed, LivingBladeMorphPose.TRANSITION_SECONDS - 1.0E-4F, 0.0);
			assertArrayEquals(rest(untamed).bend, landed.bend, EPS);
			assertArrayEquals(rest(untamed).twist, landed.twist, EPS);
			assertShows(landed, untamed);
			assertEquals(untamed ? 1.0F : 0.0F, landed.grow, EPS);
		}
	}

	@Test
	void eachSegmentTradesGeometryWhileEdgeOn() {
		// sweep the crossing: a segment's shown set may only change while it is twisted near 90 degrees
		LivingBladeMorphPose before = new LivingBladeMorphPose().sample(true, 0.0F, 0.0);
		boolean[] last = before.untamedShown.clone();
		for (float t = 0.0F; t < LivingBladeMorphPose.TRANSITION_SECONDS; t += 0.005F) {
			LivingBladeMorphPose pose = new LivingBladeMorphPose().sample(true, t, 0.0);
			for (int k = 0; k < LivingBladeMorphMesh.SEGMENTS; k++) {
				if (pose.untamedShown[k + 1] != last[k + 1]) {
					assertEquals(90.0F, pose.twist[k], 15.0F, "segment " + (k + 1) + " swapped at " + t);
				}
			}
			assertEquals(pose.untamedShown[1], pose.untamedShown[0], "the hilt follows segment 1");
			last = pose.untamedShown.clone();
		}
		assertShows(new LivingBladeMorphPose().sample(true, LivingBladeMorphPose.TRANSITION_SECONDS, 0.0), true);
	}

	@Test
	void theIdleFadesInAfterLandingAndStaysCloseToTheForm() {
		LivingBladeMorphPose landed = new LivingBladeMorphPose().sample(true, LivingBladeMorphPose.TRANSITION_SECONDS, 0.7);
		assertArrayEquals(rest(true).bend, landed.bend, 1.0E-4F);
		for (double clock = 0.0; clock < 4.0; clock += 0.05) {
			for (boolean untamed : new boolean[]{true, false}) {
				LivingBladeMorphPose idle = new LivingBladeMorphPose().sample(untamed, SETTLED, clock);
				for (int k = 0; k < LivingBladeMorphMesh.SEGMENTS; k++) {
					assertTrue(Math.abs(idle.bend[k] - rest(untamed).bend[k]) < 6.0F);
					assertTrue(Math.abs(idle.twist[k] - rest(untamed).twist[k]) < 12.0F);
				}
				assertShows(idle, untamed);
			}
		}
	}

	private static LivingBladeMorphPose rest(boolean untamed) {
		LivingBladeMorphPose pose = new LivingBladeMorphPose();
		for (int k = 0; k < LivingBladeMorphMesh.SEGMENTS; k++) {
			pose.bend[k] = untamed ? LivingBladeMorphMesh.UNTAMED_BEND[k] : LivingBladeMorphMesh.TAME_BEND[k];
			pose.twist[k] = untamed ? 180.0F : 0.0F;
		}
		return pose;
	}

	private static void assertShows(LivingBladeMorphPose pose, boolean untamed) {
		for (boolean shown : pose.untamedShown) {
			assertEquals(untamed, shown);
		}
	}
}

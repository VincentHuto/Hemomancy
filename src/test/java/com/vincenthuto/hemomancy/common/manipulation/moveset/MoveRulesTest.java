package com.vincenthuto.hemomancy.common.manipulation.moveset;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoveRulesTest {
	private static final double EPSILON = 1.0E-9D;

	@Test
	void noInputRushesAlongTheLookLaidFlat() {
		Vec3 rush = MoveRules.rushVelocity(Vec3.ZERO, new Vec3(0.0D, -0.8D, 0.6D), 0.9D);
		assertEquals(0.0D, rush.x, EPSILON);
		assertEquals(0.9D, rush.z, EPSILON);
		assertEquals(MoveRules.RUSH_LIFT, rush.y, EPSILON);
	}

	@Test
	void inputWinsOverTheLook() {
		Vec3 rush = MoveRules.rushVelocity(new Vec3(1.0D, 0.0D, 0.0D), new Vec3(0.0D, 0.0D, 1.0D), 0.9D);
		assertEquals(0.9D, rush.x, EPSILON);
		assertEquals(0.0D, rush.z, EPSILON);
		assertTrue(rush.y >= 0.1D, "the rush must lift off the ground");
	}

	@Test
	void lookingStraightDownWithNoInputOnlyLifts() {
		Vec3 rush = MoveRules.rushVelocity(Vec3.ZERO, new Vec3(0.0D, -1.0D, 0.0D), 0.9D);
		assertEquals(0.0D, rush.horizontalDistance(), EPSILON);
		assertEquals(MoveRules.RUSH_LIFT, rush.y, EPSILON);
	}

	@Test
	void clingWinsTheLatch() {
		assertEquals(MoveRules.Latch.CLING, MoveRules.latch(true, true));
		assertEquals(MoveRules.Latch.CLING, MoveRules.latch(true, false));
		assertEquals(MoveRules.Latch.TENDON, MoveRules.latch(false, true));
		assertEquals(MoveRules.Latch.NONE, MoveRules.latch(false, false));
	}

	@Test
	void aLeapIntoTheWallStillLeavesIt() {
		Vec3 out = new Vec3(0.0D, 0.0D, -1.0D);
		Vec3 leap = MoveRules.leapVelocity(new Vec3(0.0D, 0.0D, 1.0D), out, 0.9D);
		assertEquals(0.9D * MoveRules.LEAP_PUSH_OFF, leap.dot(out), EPSILON);
		Vec3 away = MoveRules.leapVelocity(new Vec3(0.0D, 0.0D, -1.0D), out, 0.9D);
		assertEquals(0.9D, away.dot(out), EPSILON);
	}

	@Test
	void onlyAShortTapRushesOnReleaseWhenTheRushIsNotOnThePress() {
		assertTrue(MoveRules.rushesOnRelease(false, 4, 5));
		assertFalse(MoveRules.rushesOnRelease(false, 5, 5));
		assertFalse(MoveRules.rushesOnRelease(true, 0, 5));
	}

	@Test
	void theFaceAheadIsTriedFirstAndATopNever() {
		var faces = MoveRules.clingFaces(new Vec3(0.0D, 0.0D, 1.0D));
		assertEquals(Direction.NORTH, faces.getFirst(), "looking south, the wall ahead shows its north face");
		assertFalse(faces.contains(Direction.UP), "standing on a block is not a cling");
		assertEquals(Direction.DOWN, MoveRules.clingFaces(new Vec3(0.0D, 1.0D, 0.0D)).getFirst(),
				"looking up, the ceiling comes first");
	}

	@Test
	void aHaulClingsOnlyNearItsEnd() {
		assertTrue(MoveRules.clingsOnArrival(MoveRules.ARRIVAL_CLING_DISTANCE));
		assertFalse(MoveRules.clingsOnArrival(MoveRules.ARRIVAL_CLING_DISTANCE + 0.01D));
		assertFalse(MoveRules.clingsOnArrival(Double.POSITIVE_INFINITY));
	}

	/** The owner's ruling of 2026-11-25: a sprint held on the shared key throws no line at the ground ahead. */
	@Test
	void tendonIgnoresTheFloorUnderfoot() {
		assertFalse(MoveRules.tendonTakes(Direction.UP, 64.0D, 64.0D, 0.6D), "the floor the player stands on");
		assertFalse(MoveRules.tendonTakes(Direction.UP, 64.6D, 64.0D, 0.6D), "a step the player could run up");
		assertTrue(MoveRules.tendonTakes(Direction.UP, 65.0D, 64.0D, 0.6D), "a ledge");
		assertTrue(MoveRules.tendonTakes(Direction.NORTH, 64.0D, 64.0D, 0.6D), "a wall");
		assertTrue(MoveRules.tendonTakes(Direction.DOWN, 67.0D, 64.0D, 0.6D), "a ceiling");
	}
}

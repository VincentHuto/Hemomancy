package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Glacial Course: the press, the glide, laying ahead, the hold and the bridge. */
class GlacialCourseRulesTest {
	private static final double EPSILON = 1.0E-9D;

	@Test
	void anUnheldGlideCoversTenToTwelveBlocks() {
		double distance = GlacialCourseRules.glideDistance();
		assertTrue(distance >= 10.0D && distance <= 12.0D, "the glide covered " + distance);
	}

	@Test
	void theGlideKeepsItsSpeedAndTakesAFasterPush() {
		assertEquals(1.05D * 0.94D, GlacialCourseRules.nextSpeed(1.05D, 0.3D, 1, false), EPSILON);
		assertEquals(1.05D * 0.94D, GlacialCourseRules.nextSpeed(0.5D, 1.05D, 9, false), EPSILON, "a kick-off's push is kept");
	}

	@Test
	void steeringNeverTurnsMoreThanSixDegreesAndFollowsTheInput() {
		Vec3 east = new Vec3(1.0D, 0.0D, 0.0D);
		Vec3 turned = GlacialCourseRules.steer(east, new Vec3(0.0D, 0.0D, 1.0D));
		double degrees = Math.toDegrees(Math.acos(turned.dot(east)));
		assertEquals(6.0D, degrees, 1.0E-6D);
		assertTrue(turned.z > 0.0D, "it turned toward the input");
		Vec3 close = GlacialCourseRules.steer(east, new Vec3(1.0D, 0.0D, 0.05D));
		assertTrue(Math.toDegrees(Math.acos(close.dot(east))) < 6.0D, "a small turn is made whole");
		assertEquals(east, GlacialCourseRules.steer(east, Vec3.ZERO), "no input keeps the heading");
	}

	@Test
	void theHeadingIsTheInputElseTheLookLaidFlat() {
		Vec3 byInput = GlacialCourseRules.heading(new Vec3(0.0D, 0.0D, 2.0D), new Vec3(1.0D, -0.5D, 0.0D));
		assertEquals(1.0D, byInput.z, EPSILON);
		Vec3 byLook = GlacialCourseRules.heading(Vec3.ZERO, new Vec3(1.0D, -0.5D, 0.0D));
		assertEquals(1.0D, byLook.x, EPSILON);
		assertEquals(0.0D, byLook.y, EPSILON);
	}

	@Test
	void theLeadAtOneBlockATickAndAHundredMillisecondsIsFourBlocks() {
		assertEquals(4.0D, GlacialCourseRules.lead(1.0D, 100), EPSILON);
		assertEquals(2.0D, GlacialCourseRules.lead(1.0D, 0), EPSILON);
	}

	@Test
	void theCrossedCellsOfADiagonalLeaveNoCornerGap() {
		Vec3 feet = new Vec3(0.5D, 64.0D, 0.5D);
		List<long[]> cells = GlacialCourseRules.crossed(feet, new Vec3(1.0D, 0.0D, 1.0D), 4.0D);
		Set<Long> keys = new HashSet<>();
		for (long[] xz : cells) keys.add(BlockPos.asLong((int) xz[0], 0, (int) xz[1]));
		// A diagonal step from cell (n, n) to (n + 1, n + 1) passes the box over both corner cells as well.
		for (int n = 0; n < 2; n++) {
			assertTrue(keys.contains(BlockPos.asLong(n, 0, n)), "the diagonal skipped (" + n + ", " + n + ")");
			assertTrue(keys.contains(BlockPos.asLong(n + 1, 0, n)), "a corner gap at (" + (n + 1) + ", " + n + ")");
			assertTrue(keys.contains(BlockPos.asLong(n, 0, n + 1)), "a corner gap at (" + n + ", " + (n + 1) + ")");
		}
		assertEquals(keys.size(), cells.size(), "a cell was listed twice");
	}

	@Test
	void aCellTakesAirOrAWaterSourceNeverLavaOrASolid() {
		assertTrue(GlacialCourseRules.mayLay(GlacialCourseRules.Cell.WATER_SOURCE, false));
		assertTrue(GlacialCourseRules.mayLay(GlacialCourseRules.Cell.AIR, true));
		assertFalse(GlacialCourseRules.mayLay(GlacialCourseRules.Cell.AIR, false), "the glide alone freezes only water");
		assertFalse(GlacialCourseRules.mayLay(GlacialCourseRules.Cell.LAVA, true));
		assertFalse(GlacialCourseRules.mayLay(GlacialCourseRules.Cell.OTHER, true));
	}

	@Test
	void theSeventeenthAirCellIsRefused() {
		assertTrue(GlacialCourseRules.airAllowed(15));
		assertFalse(GlacialCourseRules.airAllowed(16));
	}

	@Test
	void aPulseIsFreeOnlyOnIceTheCourseDidNotLay() {
		assertTrue(GlacialCourseRules.freePulse(true, false, false));
		assertFalse(GlacialCourseRules.freePulse(true, true, false), "its own road is paid");
		assertFalse(GlacialCourseRules.freePulse(true, false, true), "a pulse that lays a new cell is paid");
		assertFalse(GlacialCourseRules.freePulse(false, false, false));
		assertEquals(0.0D, GlacialCourseRules.pulsePrice(true), EPSILON);
		assertEquals(6.0D, GlacialCourseRules.pulsePrice(false), EPSILON);
	}

	@Test
	void theHoldIsRefusedWhenPlainBloodsLatchWouldTakeSomething() {
		assertTrue(GlacialCourseRules.holdTakes(true, MoveRules.Latch.NONE));
		assertFalse(GlacialCourseRules.holdTakes(true, MoveRules.Latch.CLING));
		assertFalse(GlacialCourseRules.holdTakes(true, MoveRules.Latch.TENDON));
		assertFalse(GlacialCourseRules.holdTakes(false, MoveRules.Latch.NONE), "no slide, nothing to pave");
	}

	@Test
	void theHoldsFloorIsPointFourToTickFortyAndNothingByAHundred() {
		assertEquals(0.4D, GlacialCourseRules.floor(10), EPSILON);
		assertEquals(0.4D, GlacialCourseRules.floor(40), EPSILON);
		assertEquals(0.2D, GlacialCourseRules.floor(70), EPSILON);
		assertEquals(0.0D, GlacialCourseRules.floor(100), EPSILON);
		assertEquals(0.4D, GlacialCourseRules.nextSpeed(0.1D, 0.0D, 30, true), EPSILON);
		assertTrue(GlacialCourseRules.continues(100, true));
		assertFalse(GlacialCourseRules.continues(101, true));
		assertTrue(GlacialCourseRules.continues(16, false));
		assertFalse(GlacialCourseRules.continues(17, false));
	}

	@Test
	void aSwimmerAndABodyOverNothingDoNotTakeThePress() {
		assertTrue(GlacialCourseRules.takesPress(true, false, true, false));
		assertTrue(GlacialCourseRules.takesPress(false, false, true, true), "a hop off a bank over water");
		assertFalse(GlacialCourseRules.takesPress(true, true, false, false), "a swimmer");
		assertFalse(GlacialCourseRules.takesPress(false, false, true, false), "airborne over nothing");
	}

	@Test
	void aPressOnFrozenCruorCostsFive() {
		assertEquals(20.0D, GlacialCourseRules.pressPrice(false), EPSILON);
		assertEquals(5.0D, GlacialCourseRules.pressPrice(true), EPSILON);
	}

	@Test
	void aKickOffTakesASetBodyOutOfSet() {
		assertTrue(GlacialCourseRules.kicksOff(3));
		assertFalse(GlacialCourseRules.kicksOff(2));
		assertFalse(GlacialCourseRules.kicksOff(GlacialCourseRules.afterKick(3)));
	}

	@Test
	void theCourseLaysAtTheFeetsLevelAndNeverClimbs() {
		assertEquals(63, GlacialCourseRules.layY(64.0D, Integer.MAX_VALUE));
		assertEquals(63, GlacialCourseRules.layY(65.2D, 63), "a hop does not lift the road");
		assertEquals(61, GlacialCourseRules.layY(62.0D, 63), "a fall lays lower");
	}

	@Test
	void theBridgeIsThreeWideAndTwelveLong() {
		List<BlockPos> bridge = GlacialCourseRules.bridge(new BlockPos(0, 64, 0), new Vec3(0.0D, -0.2D, 1.0D));
		assertEquals(36, bridge.size());
		assertEquals(new BlockPos(0, 63, 1), bridge.get(0));
		assertTrue(bridge.contains(new BlockPos(1, 63, 12)) && bridge.contains(new BlockPos(-1, 63, 12)));
		assertNull(GlacialCourseRules.bridgeStart(new BlockPos(0, 64, 0), new Vec3(0.0D, -1.0D, 0.0D)));
	}
}

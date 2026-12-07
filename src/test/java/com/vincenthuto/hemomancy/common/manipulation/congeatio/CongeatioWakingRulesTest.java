package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Congeatio blood woken (ground blood, stage 3): the slick's slide, the front's run and the looks' cue counts. */
class CongeatioWakingRulesTest {
	@Test
	void theApprovedNumbers() {
		assertEquals(100, CongeatioWakingRules.GLAZE_TICKS);
		assertEquals(2, CongeatioWakingRules.CLIMBED);
		assertEquals(3.0F, CongeatioWakingRules.CLIMB_DAMAGE);
		assertEquals(30, CongeatioWakingRules.FRONT_TICKS);
		assertEquals(SympathyRules.REACH, CongeatioWakingRules.FRONT_REACH, 1.0E-9D);
		assertEquals(60, CongeatioWakingRules.SET_TICKS);
		assertTrue(CongeatioWakingRules.GLAZE_TICKS <= SympathyRules.TURNED_TICKS, "the glaze outlasts the longest turn");
	}

	@Test
	void aBodyOnTheSlickKeepsItsWayAndCannotStop() {
		Vec3 next = CongeatioWakingRules.slide(new Vec3(0.3D, 0.0D, 0.0D), Vec3.ZERO);
		assertEquals(0.3D * CongeatioWakingRules.SLIDE_KEEP, next.length(), 1.0E-9D, "it kept its way although it wants to stop");
		assertEquals(0.0D, next.z, 1.0E-9D);
		assertEquals(0.0D, next.y, 1.0E-9D);
		assertNull(CongeatioWakingRules.slide(new Vec3(0.01D, 0.0D, 0.0D), new Vec3(0.2D, 0.0D, 0.0D)), "a body standing still is not carried");
		Vec3 fast = CongeatioWakingRules.slide(new Vec3(2.0D, 0.0D, 0.0D), Vec3.ZERO);
		assertEquals(CongeatioWakingRules.SLIDE_MOST, fast.length(), 1.0E-9D);
		Vec3 pushed = CongeatioWakingRules.slide(new Vec3(0.1D, 0.0D, 0.0D), new Vec3(0.25D, 0.0D, 0.0D));
		assertEquals(0.25D, pushed.length(), 1.0E-9D, "a body that wants more speed gets it");
	}

	@Test
	void aBodyOnTheSlickCannotTurnSharply() {
		Vec3 next = CongeatioWakingRules.slide(new Vec3(0.3D, 0.0D, 0.0D), new Vec3(-0.3D, 0.0D, 0.05D));
		double turned = Math.toDegrees(Math.atan2(next.z, next.x));
		assertEquals(CongeatioWakingRules.SLIDE_TURN_DEGREES, turned, 1.0E-6D, "it turned more than the slick allows");
		Vec3 gentle = CongeatioWakingRules.slide(new Vec3(0.3D, 0.0D, 0.0D), new Vec3(0.3D, 0.0D, 0.01D));
		assertTrue(Math.toDegrees(Math.atan2(gentle.z, gentle.x)) < CongeatioWakingRules.SLIDE_TURN_DEGREES);
	}

	@Test
	void theFrontRunsOutToReachInItsTime() {
		assertEquals(0.0D, CongeatioWakingRules.front(0.0D), 1.0E-9D);
		assertEquals(CongeatioWakingRules.FRONT_REACH, CongeatioWakingRules.front(CongeatioWakingRules.FRONT_TICKS), 1.0E-9D);
		assertEquals(CongeatioWakingRules.FRONT_REACH, CongeatioWakingRules.front(500.0D), 1.0E-9D);
		double last = -1.0D;
		for (int age = 0; age <= CongeatioWakingRules.FRONT_TICKS; age++) {
			double now = CongeatioWakingRules.front(age);
			assertTrue(now >= last, "the front fell back");
			last = now;
		}
		assertEquals(SympathyRules.majorDamage(20.0F), CongeatioWakingRules.frontDamage(20.0F), 1.0E-6F);
	}

	@Test
	void theCuesCarryTheFacing() {
		for (int facing = 0; facing < 6; facing++) {
			int cue = CongeatioWakingRules.facingCue(facing);
			assertTrue(cue >= 1 && cue <= 6);
			assertEquals(facing, CongeatioWakingRules.facingOf(cue));
		}
	}
}

package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lux blood woken (ground blood, stage 3): the eye's catch, its answers and the looks' cue counts. */
class LuxWakingRulesTest {
	@Test
	void theApprovedNumbers() {
		assertEquals(3.0F, LuxWakingRules.SWEEP_DAMAGE);
		assertEquals(120, LuxWakingRules.EYE_TICKS);
		assertEquals(4.0D, LuxWakingRules.CATCH_REACH, 1.0E-9D);
		assertTrue(LuxWakingRules.LIGHT_TICKS <= SympathyRules.TURNED_TICKS, "the light outlasts the longest turn");
		assertEquals(0, LuxWakingRules.LIGHT_GAP % SympathyRules.ROLL_TICKS, "the light's gap is not a whole number of visits");
		assertEquals(SympathyRules.majorTargets(20.0F), LuxWakingRules.answers(20.0F));
		assertEquals(SympathyRules.majorDamage(40.0F), LuxWakingRules.answerDamage(40.0F), 1.0E-6F);
	}

	@Test
	void theEyeCatchesAShotWhosePathComesNear() {
		Vec3 eye = Vec3.ZERO;
		assertTrue(LuxWakingRules.catches(eye, new Vec3(3.0D, 0.0D, 0.0D), new Vec3(-1.0D, 0.0D, 0.0D)), "a shot inside the reach was missed");
		assertFalse(LuxWakingRules.catches(eye, new Vec3(6.0D, 0.0D, 0.0D), new Vec3(-1.0D, 0.0D, 0.0D)), "a shot still far off was caught");
		assertTrue(LuxWakingRules.catches(eye, new Vec3(-5.0D, 3.5D, 0.0D), new Vec3(10.0D, 0.0D, 0.0D)),
				"a fast shot crossing the reach in one tick passed");
		assertFalse(LuxWakingRules.catches(eye, new Vec3(-5.0D, 4.5D, 0.0D), new Vec3(10.0D, 0.0D, 0.0D)), "a shot passing wide was caught");
		assertTrue(LuxWakingRules.searchReach() >= LuxWakingRules.CATCH_REACH + SpecularPaneRules.MAX_SEARCH_SPEED);
	}

	@Test
	void theCuesCarryWhatTheLooksRead() {
		for (int facing = 0; facing < 6; facing++) {
			int cue = LuxWakingRules.facingCue(facing);
			assertTrue(cue >= 1 && cue <= 6);
			assertFalse(LuxWakingRules.touchCue(cue));
			assertFalse(LuxWakingRules.rayCueOf(cue));
			assertEquals(facing, LuxWakingRules.facingOf(cue));
		}
		for (int index = 0; index < 4; index++) {
			int cue = LuxWakingRules.rayCue(index);
			assertTrue(LuxWakingRules.rayCueOf(cue));
			assertEquals(index, LuxWakingRules.rayIndex(cue));
		}
		assertTrue(LuxWakingRules.lift(0) < LuxWakingRules.lift(1), "the eye hangs as low under a ceiling as over a floor");
	}
}

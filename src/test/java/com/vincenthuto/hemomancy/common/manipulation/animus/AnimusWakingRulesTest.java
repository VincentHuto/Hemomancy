package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Animus blood woken (ground blood, stage 3): the rupture's damage, where reeled bodies meet and stop, when a reel has
 * arrived, a heart's crawl and the looks' cue counts.
 */
class AnimusWakingRulesTest {
	@Test
	void theApprovedNumbers() {
		assertEquals(100, AnimusWakingRules.BEAT_TICKS);
		assertEquals(20, AnimusWakingRules.BEAT_GAP);
		assertEquals(2, AnimusWakingRules.TENDONS);
		assertEquals(3.0F, AnimusWakingRules.SEIZE_DAMAGE);
		assertTrue(AnimusWakingRules.BEAT_TICKS <= SympathyRules.TURNED_TICKS, "a beat outlasts the longest turn");
		assertTrue(AnimusWakingRules.HEART_SPEED * AnimusWakingRules.HEART_LIFE_TICKS > SympathyRules.REACH * 2.0D,
				"a heart cannot reach a body at the edge of reach");
	}

	@Test
	void aRuptureIsTheMajorDamageAndThePressureSpent() {
		assertEquals(SympathyRules.majorDamage(20.0F), AnimusWakingRules.rupture(20.0F, 0), 1.0E-6F);
		assertEquals(SympathyRules.majorDamage(64.0F) + 6.0F, AnimusWakingRules.rupture(64.0F, 3), 1.0E-6F);
		assertEquals(SympathyRules.majorDamage(0.0F) + SchoolStateRules.ruptureDamage(5), AnimusWakingRules.rupture(0.0F, 5), 1.0E-6F);
	}

	@Test
	void twoBodiesMeetHalfwayOrAtTheOneThatStays() {
		Vec3 a = new Vec3(0.0D, 64.0D, 0.0D), b = new Vec3(4.0D, 64.0D, 0.0D);
		assertEquals(new Vec3(2.0D, 64.0D, 0.0D), AnimusWakingRules.meeting(a, b, true));
		assertEquals(a, AnimusWakingRules.meeting(a, b, false));
		Vec3 stop = AnimusWakingRules.stand(new Vec3(2.0D, 64.0D, 0.0D), b, 0.3D);
		assertEquals(2.0D + 0.3D + AnimusWakingRules.MEET_GAP, stop.x, 1.0E-9D, "a body stops short of the meeting by its half width");
		assertEquals(64.0D, stop.y, 1.0E-9D);
		Vec3 already = new Vec3(2.1D, 65.0D, 0.0D);
		assertEquals(already, AnimusWakingRules.stand(new Vec3(2.0D, 64.0D, 0.0D), already, 0.3D), "a body already there stays");
	}

	@Test
	void aReelArrivesNearItsPointStalledOrInTime() {
		int hauling = AnimusWakingRules.GRIP_TICKS + 3;
		assertTrue(AnimusWakingRules.arrived(0.3D, 0.5D, hauling));
		assertFalse(AnimusWakingRules.arrived(2.0D, 0.5D, hauling));
		assertTrue(AnimusWakingRules.arrived(2.0D, 0.0D, hauling), "stalled against a wall");
		assertFalse(AnimusWakingRules.arrived(2.0D, 0.0D, AnimusWakingRules.GRIP_TICKS + 1), "not stalled on its first ticks of hauling");
		assertTrue(AnimusWakingRules.gripping(AnimusWakingRules.GRIP_TICKS) && !AnimusWakingRules.gripping(AnimusWakingRules.GRIP_TICKS + 1));
		assertTrue(AnimusWakingRules.arrived(5.0D, 0.5D, AnimusWakingRules.REEL_TICKS));
		assertEquals(AnimusWakingRules.REEL_SPEED, AnimusWakingRules.reelSpeed(Vec3.ZERO, new Vec3(3.0D, 0.0D, 0.0D)), 1.0E-9D);
		assertEquals(0.2D, AnimusWakingRules.reelSpeed(Vec3.ZERO, new Vec3(0.2D, 0.0D, 0.0D)), 1.0E-9D);
	}

	@Test
	void aHeartCrawlsAtItsPaceAndNeverPast() {
		Vec3 at = Vec3.ZERO, body = new Vec3(3.0D, 0.0D, 4.0D);
		Vec3 next = AnimusWakingRules.crawl(at, body);
		assertEquals(AnimusWakingRules.HEART_SPEED, next.length(), 1.0E-9D);
		int ticks = 0;
		while (at.distanceTo(body) > 1.0E-9D && ticks < 100) {
			at = AnimusWakingRules.crawl(at, body);
			ticks++;
		}
		assertEquals((int) Math.ceil(5.0D / AnimusWakingRules.HEART_SPEED), ticks);
		assertEquals(body, at);
		assertEquals(new Vec3(1.0D, 2.0D + AnimusWakingRules.HEART_LIFT, 3.0D), AnimusWakingRules.heartAim(new Vec3(1.0D, 2.0D, 3.0D), 1.95D));
	}

	@Test
	void theCuesCarryFacingAndSeed() {
		for (int facing = 0; facing < 6; facing++) {
			assertEquals(facing, AnimusWakingRules.facingOf(AnimusWakingRules.facingCue(facing)));
			for (int seed : new int[] {0, 1, 517, 999}) {
				int count = AnimusWakingRules.heartCue(facing, seed);
				assertTrue(count >= 1);
				assertEquals(facing, AnimusWakingRules.facingOf(count));
				assertEquals(seed, AnimusWakingRules.heartSeed(count));
			}
			assertFalse(AnimusWakingRules.touchCue(AnimusWakingRules.facingCue(facing)));
		}
		assertTrue(AnimusWakingRules.touchCue(AnimusWakingRules.TOUCH_CUE));
	}
}

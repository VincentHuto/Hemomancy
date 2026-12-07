package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Flammeus blood woken (ground blood, stage 2): the burst takes half the major reaction's damage and the napalm the other
 * half over its pulses; a jet's cone; an orb's heading; the looks' cue counts.
 */
class FlammeusWakingRulesTest {
	@Test
	void theBurstAndTheNapalmShareTheMajorDamage() {
		assertEquals(6.0F, FlammeusWakingRules.burstDamage(64.0F), 1.0E-6F);
		assertEquals(3.0F, FlammeusWakingRules.burstDamage(0.0F), 1.0E-6F);
		assertEquals(6, FlammeusWakingRules.pulses());
		assertEquals(1.0F, FlammeusWakingRules.napalmPulse(64.0F), 1.0E-6F);
		assertEquals(6.0F, FlammeusWakingRules.napalmPulse(64.0F) * FlammeusWakingRules.pulses(), 1.0E-5F,
				"six pulses of a 64 mL pool's napalm burn the other half");
		assertEquals(0.5F, FlammeusWakingRules.napalmPulse(0.0F), 1.0E-6F);
	}

	@Test
	void theApprovedNumbers() {
		assertEquals(100, FlammeusWakingRules.FLAME_TICKS);
		assertEquals(20, FlammeusWakingRules.FLAME_BURN_GAP);
		assertEquals(1.0F, FlammeusWakingRules.FLAME_DAMAGE);
		assertEquals(80, FlammeusWakingRules.FLAME_SEARING_TICKS);
		assertEquals(2, FlammeusWakingRules.SPURTS);
		assertEquals(4.0D, FlammeusWakingRules.SPURT_RANGE);
		assertEquals(25.0D, FlammeusWakingRules.SPURT_HALF_ANGLE);
		assertEquals(3.0F, FlammeusWakingRules.SPURT_DAMAGE);
		assertEquals(2.5D, FlammeusWakingRules.BURST_REACH);
		assertEquals(0.45D, FlammeusWakingRules.ORB_SPEED);
		assertEquals(60, FlammeusWakingRules.ORB_LIFE_TICKS);
		assertEquals(120, FlammeusWakingRules.NAPALM_TICKS);
		assertEquals(20, FlammeusWakingRules.NAPALM_GAP);
	}

	@Test
	void aJetMeetsWhatLiesInItsCone() {
		Vec3 aim = new Vec3(1.0D, 0.0D, 0.0D);
		assertTrue(FlammeusWakingRules.inSpurt(aim, new Vec3(3.0D, 0.5D, 0.0D), 0.3D), "straight ahead");
		assertFalse(FlammeusWakingRules.inSpurt(aim, new Vec3(-3.0D, 0.0D, 0.0D), 0.3D), "behind the mouth");
		assertFalse(FlammeusWakingRules.inSpurt(aim, new Vec3(2.0D, 2.0D, 0.0D), 0.3D), "45 degrees off");
		assertFalse(FlammeusWakingRules.inSpurt(aim, new Vec3(4.6D, 0.0D, 0.0D), 0.3D), "beyond the jet's reach");
		assertTrue(FlammeusWakingRules.inSpurt(aim, new Vec3(0.2D, 0.0D, 0.1D), 0.3D), "a body over the mouth");
	}

	@Test
	void anUnaimedJetRisesOffItsSurface() {
		Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
		for (double turn = 0.0D; turn < 1.0D; turn += 0.125D) {
			for (double rise = 0.0D; rise <= 1.0D; rise += 0.25D) {
				Vec3 heading = FlammeusWakingRules.spurtHeading(up, new Vec3(1.0D, 0.0D, 0.0D), new Vec3(0.0D, 0.0D, 1.0D), turn, rise);
				assertEquals(1.0D, heading.length(), 1.0E-9D);
				double degrees = Math.toDegrees(Math.asin(heading.y));
				assertTrue(degrees >= FlammeusWakingRules.SPURT_LEAST_RISE - 1.0E-6D
						&& degrees <= FlammeusWakingRules.SPURT_MOST_RISE + 1.0E-6D, "rose " + degrees);
			}
		}
	}

	@Test
	void anOrbTurnsTowardItsBodyAtItsPace() {
		Vec3 heading = FlammeusWakingRules.launch(new Vec3(0.0D, 1.0D, 0.0D), new Vec3(3.0D, 0.0D, 0.0D));
		assertEquals(FlammeusWakingRules.ORB_SPEED, heading.length(), 1.0E-9D);
		assertTrue(heading.y > 0.0D && heading.x > 0.0D, "an orb leaves rising toward its body");
		Vec3 at = Vec3.ZERO;
		Vec3 body = new Vec3(3.0D, 0.0D, 0.0D);
		int ticks = 0;
		while (at.distanceTo(body) > FlammeusWakingRules.ORB_STICK_REACH && ticks < FlammeusWakingRules.ORB_LIFE_TICKS) {
			heading = FlammeusWakingRules.steer(heading, body.subtract(at));
			assertEquals(FlammeusWakingRules.ORB_SPEED, heading.length(), 1.0E-9D);
			at = at.add(heading);
			ticks++;
		}
		assertTrue(ticks < 20, "an orb three blocks off took " + ticks + " ticks to arrive");
	}

	@Test
	void theCuesCarryTheirFacingAndKind() {
		for (int facing = 0; facing < 6; facing++) {
			int count = FlammeusWakingRules.turnCue(facing);
			assertTrue(count >= 1, "a cue count is never empty");
			assertEquals(facing, FlammeusWakingRules.facingOf(count));
			assertFalse(FlammeusWakingRules.touchCue(count));
		}
		assertTrue(FlammeusWakingRules.touchCue(FlammeusWakingRules.TOUCH_CUE));
	}
}

package com.vincenthuto.hemomancy.common.world.ground.pool;

import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ground blood stage 1: how much a Harbinger's violence spills and how far a hit throws it. A kill spills half the
 * body's health in mL, a hit two plus half the damage, a cast a tenth of what it paid, each capped; a hit throws one to
 * three drops away from the attacker, harder for a harder hit.
 */
class SpillRulesTest {
	@Test
	void theAmountsFollowTheBodyTheHitAndThePrice() {
		assertEquals(10.0F, SpillRules.killMl(20.0F), 1.0E-6F);
		assertEquals(40.0F, SpillRules.killMl(200.0F), 1.0E-6F, "a kill leaves at most 40 mL");
		assertEquals(4.0F, SpillRules.hitMl(4.0F), 1.0E-6F);
		assertEquals(12.0F, SpillRules.hitMl(40.0F), 1.0E-6F, "a hit throws at most 12 mL");
		assertEquals(5.0F, SpillRules.castMl(50.0D), 1.0E-6F);
		assertEquals(10.0F, SpillRules.castMl(500.0D), 1.0E-6F, "a cast spills at most 10 mL");
		assertEquals(0.0F, SpillRules.castMl(0.0D), 1.0E-6F);
	}

	@Test
	void theChancesAndClocksAreThePlansNumbers() {
		assertEquals(0.35F, SpillRules.KILL_CHANCE);
		assertEquals(0.17F, SpillRules.HIT_CHANCE);
		assertEquals(0.25F, SpillRules.BLEED_CHANCE);
		assertEquals(0.10F, SpillRules.CAST_CHANCE);
		assertEquals(4.0F, SpillRules.BLEED_ML);
		assertEquals(40, SpillRules.BLEED_CHECK_TICKS);
		assertEquals(10, SpillRules.HIT_ROLL_GAP_TICKS);
		assertEquals(20, SpillRules.CAST_ROLL_GAP_TICKS);
		assertEquals(600, SpillRules.BLEED_CREDIT_TICKS);
		assertEquals(6.0D, SpillRules.MAX_THROW);
	}

	@Test
	void aHitThrowsOneToThreeDrops() {
		RandomSource random = RandomSource.create(42L);
		for (int i = 0; i < 200; i++) {
			for (float damage : new float[]{0.0F, 1.0F, 6.0F, 20.0F, 200.0F}) {
				int drops = SpillRules.drops(damage, random);
				assertTrue(drops >= 1 && drops <= 3, "drops " + drops + " for " + damage);
			}
		}
		assertEquals(1, SpillRules.drops(1.0F, RandomSource.create(7L)), "a light hit throws one drop");
	}

	@Test
	void dropsFlyAwayFromTheAttackerAndFartherForAHarderHit() {
		Vec3 away = new Vec3(1.0D, 0.0D, 0.0D);
		for (long seed = 0L; seed < 50L; seed++) {
			Vec3 light = SpillRules.throwVelocity(away, 1.0F, RandomSource.create(seed));
			Vec3 hard = SpillRules.throwVelocity(away, 20.0F, RandomSource.create(seed));
			assertTrue(light.x > 0.0D && hard.x > 0.0D, "away from the attacker");
			assertTrue(Math.abs(hard.z) < hard.x, "inside the cone");
			assertTrue(hard.horizontalDistance() > light.horizontalDistance(), "a harder hit throws farther");
			assertTrue(hard.y > 0.0D, "a drop leaves the wound rising");
		}
	}

	@Test
	void aThrowStraightUpOrDownStillLeavesTheWound() {
		Vec3 velocity = SpillRules.throwVelocity(Vec3.ZERO, 5.0F, RandomSource.create(3L));
		assertTrue(velocity.lengthSqr() > 0.0D);
	}
}

package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Flammeus): the vitric seed's charge, blast, chip and spend. */
class VitricSeedRulesTest {
	@Test
	void strengthHasAFloorAndIsFullAtForty() {
		assertEquals(0.2D, VitricSeedRules.strength(0.0D), 1.0E-9D);
		assertEquals(0.25D, VitricSeedRules.strength(10.0D), 1.0E-9D);
		assertEquals(1.0D, VitricSeedRules.strength(40.0D), 1.0E-9D);
		assertEquals(1.0D, VitricSeedRules.strength(55.0D), 1.0E-9D);
		assertEquals(10.0D, VitricSeedRules.charged(0.0D, 1.0D), 1.0E-9D, "a full pulse buys 10 ticks of charge");
		assertEquals(5.0D, VitricSeedRules.charged(0.0D, 0.5D), 1.0E-9D, "a dry pulse swells it slower");
		assertEquals(40.0D, VitricSeedRules.charged(35.0D, 1.0D), 1.0E-9D);
	}

	@Test
	void theBlastGrowsWithStrength() {
		assertEquals(1.5D, VitricSeedRules.radius(0.0D), 1.0E-9D);
		assertEquals(4.0D, VitricSeedRules.radius(1.0D), 1.0E-9D);
		assertEquals(12.0D, VitricSeedRules.damage(1.0D), 1.0E-9D);
		assertEquals(3.0D, VitricSeedRules.damage(0.25D), 1.0E-9D);
		assertEquals(1.0D, VitricSeedRules.knockback(1.0D), 1.0E-9D);
	}

	@Test
	void aPopChipsTheBurnAndAFullSeedSpendsIt() {
		assertEquals(0.625D, VitricSeedRules.combustionShare(0.25D), 1.0E-9D, "one pulse cashes 0.625 of the bonus");
		assertEquals(1.0D, VitricSeedRules.combustionShare(1.0D), 1.0E-9D);
		assertFalse(VitricSeedRules.spends(0.5D));
		assertFalse(VitricSeedRules.spends(0.74D));
		assertTrue(VitricSeedRules.spends(0.75D), "three pulses spend the burn");
		assertTrue(VitricSeedRules.spends(1.0D), "a full-charge cast on R spends, as today");
		assertEquals(20, VitricSeedRules.CHIP_TICKS, "a chip is one depth step");
	}

	@Test
	void theSeedFollowsTheAimAtMostOneAndAHalfATick() {
		Vec3 seed = new Vec3(0.0D, 0.0D, 0.0D);
		assertEquals(1.5D, VitricSeedRules.follow(seed, new Vec3(10.0D, 0.0D, 0.0D)).x, 1.0E-9D);
		assertEquals(new Vec3(1.0D, 0.0D, 0.0D), VitricSeedRules.follow(seed, new Vec3(1.0D, 0.0D, 0.0D)));
	}

	@Test
	void theSeedIsHeldTwoBlocksOut() {
		Vec3 eye = new Vec3(0.0D, 1.6D, 0.0D);
		Vec3 look = new Vec3(0.0D, 0.0D, 1.0D);
		assertEquals(2.0D, VitricSeedRules.held(eye, look, eye.add(0.0D, 0.0D, 0.5D)).distanceTo(eye), 1.0E-9D);
		Vec3 far = eye.add(0.0D, 0.0D, 9.0D);
		assertEquals(far, VitricSeedRules.held(eye, look, far));
	}

	@Test
	void theCuesCarryPulsesAndTheirFlags() {
		assertEquals(1, VitricSeedRules.seedCue(0.0D, false));
		assertEquals(5, VitricSeedRules.seedCue(40.0D, false));
		assertEquals(13, VitricSeedRules.seedCue(40.0D, true));
		assertEquals(1 + 2 + 16, VitricSeedRules.burstCue(20.0D, false, true));
		assertEquals(1 + 4 + 8, VitricSeedRules.burstCue(40.0D, true, false));
	}
}

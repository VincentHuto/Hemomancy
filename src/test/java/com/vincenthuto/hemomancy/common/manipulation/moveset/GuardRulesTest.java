package com.vincenthuto.hemomancy.common.manipulation.moveset;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuardRulesTest {
	private static final Vec3 LOOK = new Vec3(0.0D, 0.0D, 1.0D);

	private static Vec3 at(double degrees) {
		double radians = Math.toRadians(degrees);
		return new Vec3(Math.sin(radians), 0.0D, Math.cos(radians));
	}

	@Test
	void theArcReachesNinetyNineDegreesButNotOneHundredAndOne() {
		assertTrue(GuardRules.inArc(LOOK, at(99.0D), 100.0D));
		assertTrue(GuardRules.inArc(LOOK, at(-99.0D), 100.0D));
		assertFalse(GuardRules.inArc(LOOK, at(101.0D), 100.0D));
		assertFalse(GuardRules.inArc(LOOK, at(180.0D), 100.0D));
	}

	@Test
	void theArcIsMeasuredOnTheGround() {
		assertTrue(GuardRules.inArc(LOOK, new Vec3(0.0D, 5.0D, 1.0D), 100.0D), "a hit from high in front is frontal");
		assertTrue(GuardRules.inArc(LOOK, new Vec3(0.0D, -3.0D, 0.0D), 100.0D), "a hit from straight below is frontal");
	}

	@Test
	void theBlockHalvesAndPricesEachPoint() {
		assertEquals(5.0F, GuardRules.blocked(10.0F, 0.5D));
		assertEquals(20.0D, GuardRules.price(5.0F, 4.0D));
		assertEquals(0.0F, GuardRules.blocked(0.0F, 0.5D));
		assertEquals(10.0F, GuardRules.blocked(10.0F, 2.0D), "a share above one takes the whole hit, never more");
	}

	@Test
	void onlyDirectHitsAreBlockable() {
		assertTrue(GuardRules.blockable(true, false));
		assertFalse(GuardRules.blockable(false, false), "nothing struck directly");
		assertFalse(GuardRules.blockable(true, true), "an explosion, a fall or a bypassing source");
	}

	@Test
	void theUpkeepFallsDueEachSecondAfterTheRaise() {
		assertFalse(GuardRules.upkeepDue(0, 20), "the raise pays the first second");
		assertFalse(GuardRules.upkeepDue(19, 20));
		assertTrue(GuardRules.upkeepDue(20, 20));
		assertTrue(GuardRules.upkeepDue(40, 20));
	}

	@Test
	void theShieldTimelineRunsZeroToOne() {
		assertEquals(0.0F, GuardRules.raise(0.0D));
		assertEquals(1.0F, GuardRules.raise(GuardRules.RAISE_TICKS));
		assertEquals(0.0F, GuardRules.struck(-1.0D));
		assertEquals(1.0F, GuardRules.struck(GuardRules.STRUCK_TICKS / 2.0D), 1.0E-6F);
		assertEquals(0.0F, GuardRules.struck(GuardRules.STRUCK_TICKS + 1.0D));
		assertEquals(1.0F, GuardRules.lowering(0.0D));
		assertEquals(0.0F, GuardRules.lowering(GuardRules.LOWER_TICKS));
	}
}

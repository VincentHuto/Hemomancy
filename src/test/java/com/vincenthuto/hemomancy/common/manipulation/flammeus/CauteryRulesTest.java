package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardRules;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Flammeus): Cautery's numbers and rules. */
class CauteryRulesTest {
	@Test
	void theGuardTakesFortyPercentInsideItsArcAndNothingOutside() {
		assertEquals(4.0F, GuardRules.blocked(10.0F, CauteryRules.BLOCK_SHARE), 1.0E-5F);
		Vec3 look = new Vec3(0.0D, 0.0D, 1.0D);
		assertTrue(GuardRules.inArc(look, new Vec3(0.9D, 0.0D, 1.0D), CauteryRules.ARC_DEGREES));
		assertFalse(GuardRules.inArc(look, new Vec3(0.0D, 0.0D, -1.0D), CauteryRules.ARC_DEGREES), "a blow from behind is not met");
		assertEquals(12.0D, CauteryRules.blockPrice(4.0D), 1.0E-9D, "3 mL a point taken off");
	}

	@Test
	void theUpkeepFallsDueOnceASecondAfterTheRaise() {
		assertFalse(CauteryRules.upkeepDue(0L), "the raise's own pulse paid the first");
		assertFalse(CauteryRules.upkeepDue(19L));
		assertTrue(CauteryRules.upkeepDue(20L));
		assertTrue(CauteryRules.upkeepDue(27L), "a late tick still owes it");
	}

	@Test
	void heatBanksOneAPointAndDoubleInTheHotRaise() {
		assertEquals(4.0D, CauteryRules.bank(0.0D, 4.0D, false), 1.0E-9D);
		assertEquals(8.0D, CauteryRules.bank(0.0D, 4.0D, true), 1.0E-9D);
		assertEquals(CauteryRules.HEAT_CAP, CauteryRules.bank(10.0D, 4.0D, false), 1.0E-9D, "heat caps at 12");
		assertEquals(2.5D, CauteryRules.bank(2.0D, 0.5D, false), 1.0E-9D, "heat is kept as a fraction");
	}

	@Test
	void theHotRaiseIsTheFirstSixTicksUnlessTheLastLowerWasTooRecent() {
		assertTrue(CauteryRules.hotRaise(0, -1));
		assertTrue(CauteryRules.hotRaise(6, -1));
		assertFalse(CauteryRules.hotRaise(7, -1));
		assertFalse(CauteryRules.hotRaise(3, 9), "a raise within 10 ticks of the last lower is not hot");
		assertTrue(CauteryRules.hotRaise(3, 10));
	}

	@Test
	void onlyAimedFireCarriedByAStrikerIsDrunk() {
		assertTrue(CauteryRules.drinks("minecraft:fireball", true, true, true));
		assertTrue(CauteryRules.drinks("hemomancy:living_torch_breath", true, true, true));
		assertFalse(CauteryRules.drinks("minecraft:fireball", true, true, false), "fire from outside the arc");
		assertFalse(CauteryRules.drinks("minecraft:fireball", true, false, true), "fire with nothing that carried it");
		assertFalse(CauteryRules.drinks("minecraft:mob_attack", false, true, true), "a blow that is not fire");
		for (String never : new String[] {"hemomancy:searing", "minecraft:on_fire", "minecraft:in_fire", "minecraft:hot_floor",
				"minecraft:campfire", "minecraft:lava"}) {
			assertFalse(CauteryRules.drinks(never, true, true, true), never + " is drunk");
		}
		assertEquals(6.0D, CauteryRules.drinkPrice(4.0D), 1.0E-9D, "1.5 mL a point drunk");
	}

	@Test
	void aScaldNeedsSixHeatAndAGap() {
		assertFalse(CauteryRules.scalds(5.9D));
		assertTrue(CauteryRules.scalds(6.0D));
		assertEquals(1.0D, CauteryRules.SCALD_COST, 1.0E-9D);
		assertTrue(CauteryRules.scaldReady(-1L, 100L));
		assertFalse(CauteryRules.scaldReady(95L, 100L));
		assertTrue(CauteryRules.scaldReady(90L, 100L));
	}

	@Test
	void theVentScalesWithHeatAndNeedsTwo() {
		assertFalse(CauteryRules.vents(1.9D));
		assertTrue(CauteryRules.vents(2.0D));
		assertEquals(1.0D + 0.5D * 6.0D, CauteryRules.ventDamage(6.0D), 1.0E-9D);
		assertEquals(100, CauteryRules.ventSearingTicks(6.0D));
		assertEquals(160, CauteryRules.ventSearingTicks(12.0D), "the longest Searing in the school, capped at 160");
		assertEquals(0.3D + 0.05D * 4.0D, CauteryRules.ventKnockback(4.0D), 1.0E-9D);
		assertEquals(24.0D, CauteryRules.ventPrice(12.0D), 1.0E-9D, "2 mL a heat point");
		assertFalse(CauteryRules.burnsOut(5.0D));
		assertTrue(CauteryRules.burnsOut(6.0D));
	}

	@Test
	void theSlugFliesTwoBlocksATickAndTheSplashIsAFlatFan() {
		assertEquals(1, CauteryRules.slugTicks(0.5D));
		assertEquals(3, CauteryRules.slugTicks(6.0D));
		assertEquals(Math.cos(Math.toRadians(50.0D)), CauteryRules.splashMinDot(), 1.0E-9D);
	}

	@Test
	void theCueCarriesTheHeat() {
		for (int heat = 0; heat <= 12; heat++) {
			int count = CauteryRules.cueCount(heat);
			assertTrue(count > 0);
			assertEquals(heat, CauteryRules.heatOf(count));
		}
	}
}

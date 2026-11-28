package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ductilis's one charge, the stacking Disrupted, and the arc that jumps from it (the owner's ruling of 2026-11-27). */
class DuctilisChargeRulesTest {
	@Test
	void disruptedStacksToThreeAndToFiveInAFullEdaciousSet() {
		int cap = SchoolStateRules.cap(SchoolState.DISRUPTED, false);
		int raised = SchoolStateRules.cap(SchoolState.DISRUPTED, true);
		assertEquals(3, cap);
		assertEquals(5, raised);
		assertEquals(1, SchoolStateRules.build(0, 1, cap));
		assertEquals(3, SchoolStateRules.build(2, 2, cap), "a two-level lay stops at the cap");
		assertEquals(3, SchoolStateRules.build(3, 1, cap), "a full stack takes no more");
		assertEquals(5, SchoolStateRules.build(4, 2, raised));
		assertEquals(5, SchoolStateRules.build(5, 1, cap), "a level laid above the builder's cap is never lowered");
	}

	@Test
	void disruptedLastsSixSecondsAndReadsItsLevelsAsDepth() {
		assertEquals(120, DuctilisChargeRules.DURATION_TICKS);
		assertEquals(DuctilisChargeRules.DURATION_TICKS, SchoolState.DISRUPTED.duration);
		assertEquals(2, SchoolStateRules.depth(SchoolState.DISRUPTED, 2, 0, 0));
		assertEquals(5, SchoolStateRules.depth(SchoolState.DISRUPTED, 5, 0, 0));
	}

	@Test
	void eachNewLevelInterruptsForTenTicksOnly() {
		assertTrue(DuctilisChargeRules.interrupted(100, 100));
		assertTrue(DuctilisChargeRules.interrupted(109, 100));
		assertFalse(DuctilisChargeRules.interrupted(110, 100), "the rest of the state only slows");
		assertFalse(DuctilisChargeRules.interrupted(99, 100));
	}

	@Test
	void eachLevelSlowsAttacksAndCastsByFifteenPercent() {
		assertEquals(1.0F, DuctilisChargeRules.pace(0), 1.0E-6F);
		assertEquals(0.85F, DuctilisChargeRules.pace(1), 1.0E-6F);
		assertEquals(0.55F, DuctilisChargeRules.pace(3), 1.0E-6F);
		assertEquals(0.25F, DuctilisChargeRules.pace(5), 1.0E-6F);
		assertEquals(100, DuctilisChargeRules.stretchCooldown(100, 0));
		assertEquals(182, DuctilisChargeRules.stretchCooldown(100, 3), "a 100-tick cooldown at 0.55 pace");
		assertEquals(400, DuctilisChargeRules.stretchCooldown(100, 5));
	}

	@Test
	void aSlowedMobLandsItsPaceOfItsSwings() {
		for (int levels = 0; levels <= 5; levels++) {
			float debt = 0;
			int lost = 0;
			for (int swing = 0; swing < 100; swing++) {
				DuctilisChargeRules.Swing next = DuctilisChargeRules.swing(debt, levels);
				debt = next.debt();
				if (next.lost()) lost++;
			}
			assertEquals(Math.round(100 * (1 - DuctilisChargeRules.pace(levels))), lost, 1, "levels " + levels);
		}
	}

	@Test
	void anArcReachesThreeBodiesAndFourFromAFullConductor() {
		assertEquals(3, DuctilisChargeRules.arcTargets(1, 3));
		assertEquals(3, DuctilisChargeRules.arcTargets(2, 3));
		assertEquals(4, DuctilisChargeRules.arcTargets(3, 3));
		assertEquals(3, DuctilisChargeRules.arcTargets(3, 5), "three is not full for an Edacious caster");
		assertEquals(4, DuctilisChargeRules.arcTargets(5, 5));
		assertEquals(5.0D, DuctilisChargeRules.ARC_RADIUS);
		assertEquals(1, DuctilisChargeRules.ARC_LEVELS);
	}

	@Test
	void oneBodyArcsNoMoreThanEveryFifteenTicks() {
		assertTrue(DuctilisChargeRules.arcReady(100, -1));
		assertFalse(DuctilisChargeRules.arcReady(114, 100));
		assertTrue(DuctilisChargeRules.arcReady(115, 100));
	}

	@Test
	void reachingAFullStackParalysesOncePerGap() {
		assertTrue(DuctilisChargeRules.paralysesOnReaching(2, 3, 3, 500, -1));
		assertFalse(DuctilisChargeRules.paralysesOnReaching(3, 3, 3, 500, -1), "staying full is not reaching it");
		assertFalse(DuctilisChargeRules.paralysesOnReaching(1, 2, 3, 500, -1));
		assertFalse(DuctilisChargeRules.paralysesOnReaching(2, 3, 3, 599, 500), "inside the gap");
		assertTrue(DuctilisChargeRules.paralysesOnReaching(2, 3, 3, 600, 500));
		assertFalse(DuctilisChargeRules.paralysesOnReaching(3, 4, 5, 500, -1), "four is short of an Edacious full stack");
		assertTrue(DuctilisChargeRules.paralysesOnReaching(4, 5, 5, 500, -1));
		assertEquals(30, DuctilisChargeRules.FULL_PARALYSIS_TICKS);
		assertEquals(100, DuctilisChargeRules.FULL_PARALYSIS_GAP_TICKS);
	}

	@Test
	void theConductiveMarkLaysTwoLevelsAndArcsHarder() {
		assertEquals(2, DuctilisChargeRules.MARK_LEVELS);
		assertTrue(DuctilisChargeRules.MARK_ARC_DAMAGE > DuctilisChargeRules.ARC_DAMAGE);
	}
}

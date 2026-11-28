package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The weapon forms' heavy finishers (2026-11-28), finishers A: the Torch's flare, the Flail's shatter, the Axe's rip. */
final class LivingFormFinisherRulesTest {
	@Test
	void theFlareCountsWholeSecondsOfSearingLeftToFive() {
		assertEquals(0, LivingTorchBreathRules.flareSeconds(0));
		assertEquals(0, LivingTorchBreathRules.flareSeconds(-5));
		assertEquals(1, LivingTorchBreathRules.flareSeconds(1));
		assertEquals(1, LivingTorchBreathRules.flareSeconds(20));
		assertEquals(4, LivingTorchBreathRules.flareSeconds(80));
		assertEquals(5, LivingTorchBreathRules.flareSeconds(400));
	}

	@Test
	void theFlareBurnsTwoASecondAndGrowsItsCue() {
		assertEquals(0.0F, LivingTorchBreathRules.flareDamage(0));
		assertEquals(8.0F, LivingTorchBreathRules.flareDamage(4));
		assertEquals(10.0F, LivingTorchBreathRules.flareDamage(9), "the flare counts no more than five seconds");
		assertTrue(LivingTorchBreathRules.flareRadius(5) > LivingTorchBreathRules.flareRadius(1));
	}

	@Test
	void onlyTheFirstPulseToReachABurningBodyFlaresIt() {
		assertTrue(LivingTorchBreathRules.flares(true, true));
		assertFalse(LivingTorchBreathRules.flares(false, true), "a body reached earlier in the breath never flares");
		assertFalse(LivingTorchBreathRules.flares(true, false), "a body not burning has nothing to flare");
	}

	@Test
	void theShatterWaitsForASetBodyAndGrowsWithChargeAndLevel() {
		assertEquals(0.0F, LivingFlailRules.shatterDamage(2, 1.0F), "two Rime is not Set");
		assertEquals(5.0F, LivingFlailRules.shatterDamage(3, 0.0F));
		assertEquals(9.0F, LivingFlailRules.shatterDamage(3, 1.0F));
		assertEquals(7.0F, LivingFlailRules.shatterDamage(3, 0.5F));
		assertEquals(12.0F, LivingFlailRules.shatterDamage(5, 1.0F));
		assertEquals(12.0F, LivingFlailRules.shatterDamage(9, 1.0F), "levels past the most a body holds add nothing");
		assertEquals(9.0F, LivingFlailRules.shatterDamage(3, 2.0F), "charge past full adds nothing");
	}

	@Test
	void theRipIsThreeANeedleAndNeedsOne() {
		assertFalse(LivingAxeRipRules.rips(0));
		assertTrue(LivingAxeRipRules.rips(1));
		assertEquals(3.0F, LivingAxeRipRules.ripDamage(1));
		assertEquals(15.0F, LivingAxeRipRules.ripDamage(5));
		assertEquals(0.0F, LivingAxeRipRules.ripDamage(-2));
		assertTrue(LivingAxeRipRules.impactRadius(5) > LivingAxeRipRules.impactRadius(1));
	}
}

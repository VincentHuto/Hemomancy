package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A paroxysm's surge lifts a charge's strength, which a school hit carries to its target; it never lifts the work a
 * Sculpting does, which does not know its target. The dry rule softens both.
 */
class TemperChargeWorkTest {
	private static final float EPS = 1.0E-5F;

	@Test
	void aSurgeLiftsTheHitNotTheWork() {
		TemperCharge.Charge surged = new TemperCharge.Charge(EnumBloodTemper.FLAMMEUS, TemperRules.Kind.CAST,
				TemperRules.Plan.FREE, null, 80.0F, 0.0F, 1.3F);
		assertEquals(1.3F, surged.strength(), EPS);
		assertEquals(1.0F, surged.work(), EPS);
	}

	@Test
	void theDryRuleSoftensBoth() {
		TemperCharge.Charge dry = new TemperCharge.Charge(EnumBloodTemper.FLAMMEUS, TemperRules.Kind.SCULPTING,
				TemperRules.plan(0.0F, 2.0F, 0.0F, 20.0F), null, 20.0F, 1.0F, 1.0F);
		assertEquals(0.85F, dry.strength(), EPS);
		assertEquals(0.85F, dry.work(), EPS);
	}
}

package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Tenebris): the slip's numbers and rules. */
class VeilSlipRulesTest {
	@Test
	void theSlipCostsFourAPointNeverUnderThirty() {
		assertEquals(30.0D, VeilSlipRules.price(1.0D), 1.0E-9D);
		assertEquals(30.0D, VeilSlipRules.price(7.5D), 1.0E-9D);
		assertEquals(40.0D, VeilSlipRules.price(10.0D), 1.0E-9D);
		assertEquals(30.0D, VeilSlipRules.price(-3.0D), 1.0E-9D, "a blow of nothing still costs the least");
	}

	@Test
	void theSlipIsNeverCheaperPerPointTakenThanThePlainBlock() {
		// The plain block takes half a blow at 4 mL a blocked point: 4 mL for each point it takes off.
		assertEquals(MovesetTuning.DEFAULT.guardMlPerPoint(), VeilSlipRules.PLAIN_ML_PER_POINT, 1.0E-9D);
		assertEquals(MovesetTuning.DEFAULT.guardBlockShare(), VeilSlipRules.PLAIN_SHARE, 1.0E-9D);
		for (double points = 0.5D; points <= 40.0D; points += 0.5D) {
			assertTrue(VeilSlipRules.pricePerPointTaken(points, false) >= VeilSlipRules.plainPricePerPointTaken() - 1.0E-9D,
					points + " points");
			assertTrue(VeilSlipRules.pricePerPointTaken(points, true) >= VeilSlipRules.plainPricePerPointTaken() - 1.0E-9D,
					points + " points from a boss");
		}
	}

	@Test
	void theSlipTakesTheWholeBlowOrHalfFromABoss() {
		assertEquals(10.0F, VeilSlipRules.taken(10.0D, 1.0D, false), 1.0E-6F);
		assertEquals(5.0F, VeilSlipRules.taken(10.0D, 1.0D, true), 1.0E-6F);
		assertEquals(0.0F, VeilSlipRules.taken(0.0D, 1.0D, false), 1.0E-6F);
	}

	@Test
	void aDryPulseTakesItsShareNeverUnderThreeQuarters() {
		assertEquals(0.75D, VeilSlipRules.DRY_FLOOR, 1.0E-9D);
		assertEquals(9.0F, VeilSlipRules.taken(10.0D, 0.9D, false), 1.0E-6F);
		assertEquals(7.5F, VeilSlipRules.taken(10.0D, 0.4D, false), 1.0E-6F, "the floor holds");
		assertEquals(10.0F, VeilSlipRules.taken(10.0D, 1.6D, false), 1.0E-6F, "never more than the blow");
	}

	@Test
	void theRechargeOutlastsTheForgetAndAMobsNextSwing() {
		assertEquals(60, VeilSlipRules.RECHARGE_TICKS);
		// The forget (40) plus a mob's 20-tick swing lands the next blow at 60, when the slip is drawn again: at least, not past.
		assertTrue(VeilSlipRules.RECHARGE_TICKS >= VeilSlipRules.FORGET_TICKS + 20);
		assertFalse(VeilSlipRules.drawn(100L, 159L));
		assertTrue(VeilSlipRules.drawn(100L, 160L));
		assertTrue(VeilSlipRules.drawn(Long.MIN_VALUE, 0L), "a slip never spent is drawn");
	}

	@Test
	void aStrikerSlippedOnceMeetsThePlainBlockForAHundredTicks() {
		assertEquals(100, VeilSlipRules.SAME_STRIKER_TICKS);
		assertTrue(VeilSlipRules.recentlySlipped(0L, 61L));
		assertTrue(VeilSlipRules.recentlySlipped(0L, 99L));
		assertFalse(VeilSlipRules.recentlySlipped(0L, 100L));
		assertFalse(VeilSlipRules.recentlySlipped(Long.MIN_VALUE, 5L));
		assertTrue(VeilSlipRules.SAME_STRIKER_TICKS > VeilSlipRules.RECHARGE_TICKS,
				"a re-formed slip still sends the same striker to the plain block");
	}

	@Test
	void theUpkeepBurnsHalfATemperASecond() {
		assertEquals(4.0D, VeilSlipRules.upkeepMlPerSecond(), 1.0E-9D);
		assertEquals(0.5F, TemperRules.burnPerSecond(VeilSlipRules.upkeepMlPerSecond()), 1.0E-6F);
		assertTrue(VeilSlipRules.upkeepDue(-1L), "the raise pays the first");
		assertFalse(VeilSlipRules.upkeepDue(9L));
		assertTrue(VeilSlipRules.upkeepDue(10L));
	}

	@Test
	void theSlipsOnePulseBurnsByItsPrice() {
		// Read at a second, the pulse's band is the price's own: up to 45 mL burns 1.5.
		assertEquals(1.5F, TemperRules.pulseCost(VeilSlipRules.PRICE_CADENCE, VeilSlipRules.price(5.0D)), 1.0E-6F);
	}

	@Test
	void theLooksPhasesAreInOrder() {
		assertTrue(0 < VeilSlipRules.STRUCK_END);
		assertTrue(VeilSlipRules.STRUCK_END < VeilSlipRules.HANG_END);
		assertTrue(VeilSlipRules.HANG_END < VeilSlipRules.FRAY_END);
		assertTrue(VeilSlipRules.FRAY_END < VeilSlipRules.REFORM_END);
		assertEquals(VeilSlipRules.RECHARGE_TICKS, VeilSlipRules.REFORM_END);
		assertTrue(VeilSlipRules.CUE_DRAWN != VeilSlipRules.CUE_SLIPPED && VeilSlipRules.CUE_DRAWN > 0);
	}
}

package com.vincenthuto.hemomancy.common.manipulation.mortem;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Mortem): the Hunger's gestures and the draw's numbers. */
class HungerDrawRulesTest {
	private static final int QUICK = 6;

	@Test
	void aReleaseInsideTheQuickWindowBitesAndTheHoldLatchesAfterIt() {
		assertEquals(HungerDrawRules.Gesture.BITE, HungerDrawRules.released(0, QUICK, false));
		assertEquals(HungerDrawRules.Gesture.BITE, HungerDrawRules.released(QUICK - 1, QUICK, false));
		assertEquals(HungerDrawRules.Gesture.END, HungerDrawRules.released(QUICK, QUICK, false));
		assertEquals(HungerDrawRules.Gesture.END, HungerDrawRules.released(2, QUICK, true), "a latched tether never bites");
		assertFalse(HungerDrawRules.mayLatch(QUICK - 1, QUICK));
		assertTrue(HungerDrawRules.mayLatch(QUICK, QUICK));
		assertTrue(HungerDrawRules.mayLatch(HungerDrawRules.LATCH_UNTIL, QUICK));
		assertFalse(HungerDrawRules.mayLatch(HungerDrawRules.LATCH_UNTIL + 1, QUICK), "no latch after tick 40");
	}

	@Test
	void aPulseDrainsOnePlusHalfAPerAfflictionAndSpendsUpToOneOfTheBank() {
		assertEquals(1.0F, HungerDrawRules.drain(0, 1.0D), 1.0E-6F);
		assertEquals(2.5F, HungerDrawRules.drain(3, 1.0D), 1.0E-6F);
		assertEquals(4.0F, HungerDrawRules.drain(6, 1.0D), 1.0E-6F);
		assertEquals(4.0F, HungerDrawRules.drain(9, 1.0D), 1.0E-6F, "no body carries more than six");
		assertEquals(3.75F, HungerDrawRules.drain(3, 1.5D), 1.0E-6F, "Crimson Mastery scales the drain");
		assertEquals(1.0F, HungerDrawRules.bankSpent(6.0F), 1.0E-6F);
		assertEquals(0.4F, HungerDrawRules.bankSpent(0.4F), 1.0E-6F);
		assertEquals(0.0F, HungerDrawRules.bankSpent(0.0F), 1.0E-6F);
		assertEquals(3.5F, HungerDrawRules.drain(3, 1.0D) + HungerDrawRules.bankSpent(6.0F), 1.0E-6F,
				"three afflictions and a full bank: 3.5 for the same 15 mL");
		assertEquals(30.0D, HungerDrawRules.DRINK_ML * 20.0D / HungerDrawRules.CADENCE, 1.0E-9D, "30 mL a second");
	}

	@Test
	void theCommunionForksToThreeAfflictedBodiesWithinSixAndHealsNothingFromThem() {
		assertEquals(3, HungerDrawRules.MAX_FORKS);
		assertEquals(6.0D, HungerDrawRules.FORK_RANGE, 1.0E-9D);
		assertFalse(HungerDrawRules.forks(0), "an unafflicted body is never forked");
		assertTrue(HungerDrawRules.forks(1));
		assertEquals(0.0F, HungerDrawRules.forkDrain(0, 1.0D), 1.0E-6F);
		assertEquals(0.75F, HungerDrawRules.forkDrain(1, 1.0D), 1.0E-6F);
		assertEquals(1.25F, HungerDrawRules.forkDrain(3, 1.0D), 1.0E-6F);
		assertEquals(0.5F, HungerDrawRules.forkBankSpent(4.0F), 1.0E-6F);
		assertEquals(0.0F, HungerDrawRules.heal(3.0F, true), 1.0E-6F);
		assertEquals(1.5F, HungerDrawRules.heal(3.0F, false), 1.0E-6F, "the first body heals half what is drawn");
	}

	@Test
	void theTetherLetsGoAtFourteenBlocksAndTwentyTicksUnseen() {
		assertFalse(HungerDrawRules.breaks(true, true, 14.0D, 19));
		assertTrue(HungerDrawRules.breaks(true, true, 14.01D, 0));
		assertTrue(HungerDrawRules.breaks(true, true, 3.0D, 20));
		assertTrue(HungerDrawRules.breaks(false, true, 3.0D, 0), "a dead body lets go");
		assertTrue(HungerDrawRules.breaks(true, false, 3.0D, 0), "an unharmable body lets go");
	}

	@Test
	void theLatchedAccentExecutesAtThirtyPercentAndTearsAbove() {
		assertTrue(HungerDrawRules.executes(6.0F, 20.0F));
		assertTrue(HungerDrawRules.executes(5.0F, 20.0F));
		assertFalse(HungerDrawRules.executes(6.5F, 20.0F));
		assertFalse(HungerDrawRules.tearReady(HungerDrawRules.TEAR_COOLDOWN - 1));
		assertTrue(HungerDrawRules.tearReady(HungerDrawRules.TEAR_COOLDOWN));
		assertTrue(HungerDrawRules.tearReady(Long.MAX_VALUE));
	}

	@Test
	void theOpenAccentNeedsANecroticBody() {
		assertTrue(HungerDrawRules.fruits(true, true));
		assertFalse(HungerDrawRules.fruits(true, false));
		assertFalse(HungerDrawRules.fruits(false, true));
	}

	@Test
	void afflictionsAreCountedOnceEach() {
		assertEquals(0, MortemAfflictions.count(EnumSet.noneOf(MortemAfflictions.Affliction.class)));
		assertEquals(3, MortemAfflictions.count(EnumSet.of(MortemAfflictions.Affliction.NECROSIS,
				MortemAfflictions.Affliction.BLOOD_LOSS, MortemAfflictions.Affliction.GRAVE_DEBT)));
		assertEquals(6, MortemAfflictions.count(EnumSet.allOf(MortemAfflictions.Affliction.class)));
		assertEquals(6, MortemAfflictions.MAX);
	}
}

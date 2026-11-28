package com.vincenthuto.hemomancy.common.manipulation.mortem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Mortem): the Dead Pledge's numbers. */
class DeadPledgeRulesTest {
	@Test
	void pledgedAndOwedTogetherNeverPassTwelveAndTheExcessLands() {
		assertEquals(6.0F, DeadPledgeRules.deferred(6.0F, 0.0F, 0.0F), 1.0E-6F);
		assertEquals(4.0F, DeadPledgeRules.deferred(6.0F, 4.0F, 4.0F), 1.0E-6F, "the excess over the cap lands now");
		assertEquals(0.0F, DeadPledgeRules.deferred(4.0F, 8.0F, 4.0F), 1.0E-6F, "at the cap a blow lands whole");
		assertEquals(0.0F, DeadPledgeRules.deferred(-1.0F, 0.0F, 0.0F), 1.0E-6F);
	}

	@Test
	void theHeldUpkeepIsFourAndThreeAPointPledgedSinceTheLast() {
		assertEquals(4.0D, DeadPledgeRules.upkeep(0.0F), 1.0E-9D);
		assertEquals(22.0D, DeadPledgeRules.upkeep(6.0F), 1.0E-9D);
		assertEquals(8.0D, DeadPledgeRules.UPKEEP_ML * 20.0D / DeadPledgeRules.UPKEEP_CADENCE, 1.0E-9D, "8 mL a second held empty");
		assertFalse(DeadPledgeRules.upkeepDue(9));
		assertTrue(DeadPledgeRules.upkeepDue(10));
		assertEquals(0.0D, DeadPledgeRules.castUpkeep(), 1.0E-9D, "the R cast's window has no per-point charge");
	}

	@Test
	void twoFallDueOnTheCloseThenTwoEveryTenTicks() {
		assertEquals(2.0F, DeadPledgeRules.instalment(6.0F), 1.0E-6F);
		assertEquals(1.5F, DeadPledgeRules.instalment(1.5F), 1.0E-6F);
		assertEquals(0.0F, DeadPledgeRules.instalment(0.0F), 1.0E-6F);
		assertFalse(DeadPledgeRules.falls(9));
		assertTrue(DeadPledgeRules.falls(10));
		// Twelve owed on the close: 2 at once, then 2 each ten ticks, all gone fifty ticks after the close (sixty of falls).
		float owed = 12.0F;
		int lastFall = -1;
		for (int tick = 0; owed > 0.0F; tick++) {
			if (tick == 0 || DeadPledgeRules.falls(tick - lastFall)) {
				owed -= DeadPledgeRules.instalment(owed);
				lastFall = tick;
			}
		}
		assertEquals(50, lastFall);
	}

	@Test
	void aClosedPledgeLocksTheGuardForFortyTicks() {
		assertFalse(DeadPledgeRules.mayRaise(39));
		assertTrue(DeadPledgeRules.mayRaise(40));
		assertTrue(DeadPledgeRules.mayRaise(Long.MAX_VALUE));
	}

	@Test
	void owedPointsKeepFallingUnderAReRaisedPledge() {
		// Held for 80 ticks taking 12, closed at tick 80, re-raised once the lockout lets it (tick 120): the instalments run
		// on their own clock whatever the later pledge does, so twelve owed reach nothing by tick 130 and well before 140.
		int closed = DeadPledgeRules.HELD_WINDOW;
		assertTrue(DeadPledgeRules.expired(closed, false));
		assertTrue(DeadPledgeRules.mayRaise(120 - closed));
		float owed = 12.0F;
		int lastFall = -1;
		for (int tick = closed; tick <= 140; tick++) {
			if (owed > 0.0F && (tick == closed || DeadPledgeRules.falls(tick - lastFall))) {
				owed -= DeadPledgeRules.instalment(owed);
				lastFall = tick;
			}
		}
		assertEquals(0.0F, owed, 1.0E-6F);
	}

	@Test
	void redeemingTakesHalfAPointAPointAndThreeForAKillOwedFirst() {
		assertEquals(2.0F, DeadPledgeRules.redeemed(4.0F, false), 1.0E-6F);
		assertEquals(5.0F, DeadPledgeRules.redeemed(4.0F, true), 1.0E-6F);
		assertArrayEquals(new float[] { 3.0F, 0.0F }, DeadPledgeRules.redeem(4.0F, 1.0F, 2.0F), 1.0E-6F, "owed first, then pledged");
		assertArrayEquals(new float[] { 4.0F, 3.0F }, DeadPledgeRules.redeem(4.0F, 5.0F, 2.0F), 1.0E-6F);
		assertArrayEquals(new float[] { 0.0F, 0.0F }, DeadPledgeRules.redeem(1.0F, 1.0F, 9.0F), 1.0E-6F);
	}

	@Test
	void theWindowsAreEightyHeldAndSixtyCast() {
		assertFalse(DeadPledgeRules.expired(79, false));
		assertTrue(DeadPledgeRules.expired(80, false));
		assertFalse(DeadPledgeRules.expired(59, true));
		assertTrue(DeadPledgeRules.expired(60, true));
	}

	@Test
	void fallsVoidDrowningStarvingTheBorderAndItsOwnInstalmentsAreNeverPledged() {
		assertTrue(DeadPledgeRules.excluded(true, false, false, "minecraft:out_of_world"));
		assertTrue(DeadPledgeRules.excluded(false, true, false, "minecraft:fall"));
		assertTrue(DeadPledgeRules.excluded(false, false, true, "minecraft:drown"));
		assertTrue(DeadPledgeRules.excluded(false, false, false, "minecraft:starve"));
		assertTrue(DeadPledgeRules.excluded(false, false, false, "minecraft:outside_border"));
		assertTrue(DeadPledgeRules.excluded(false, false, false, "hemomancy:dead_pledge"));
		assertFalse(DeadPledgeRules.excluded(false, false, false, "minecraft:mob_attack"));
		assertFalse(DeadPledgeRules.excluded(false, false, false, "minecraft:arrow"));
	}

	@Test
	void onlyAStrikerInReachThatStruckItselfIsMarked() {
		assertTrue(DeadPledgeRules.marksStriker(true, false, 3.0D));
		assertFalse(DeadPledgeRules.marksStriker(true, true, 3.0D), "an arrow's shooter is not marked");
		assertFalse(DeadPledgeRules.marksStriker(true, false, 4.5D));
		assertFalse(DeadPledgeRules.marksStriker(false, false, 1.0D));
	}

	@Test
	void aLogoutSavesEverythingAsOwedAndKnotsCountTwoPoints() {
		assertEquals(9.0F, DeadPledgeRules.saved(4.0F, 5.0F), 1.0E-6F);
		assertEquals(12.0F, DeadPledgeRules.saved(10.0F, 10.0F), 1.0E-6F);
		assertEquals(0, DeadPledgeRules.knots(0.0F));
		assertEquals(1, DeadPledgeRules.knots(0.5F));
		assertEquals(3, DeadPledgeRules.knots(6.0F));
		assertEquals(6, DeadPledgeRules.knots(12.0F));
	}
}

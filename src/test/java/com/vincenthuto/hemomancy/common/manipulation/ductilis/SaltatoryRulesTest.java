package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The signal run, Ductilis's school movement (blood moveset, stage 3): its node, its leg, its pace, contact and chain. */
class SaltatoryRulesTest {
	private static final Vec3 EYE = new Vec3(0.0D, 1.6D, 0.0D);
	private static final Vec3 EAST = new Vec3(1.0D, 0.0D, 0.0D);

	private static SaltatoryRules.Body body(int id, double x, double z, boolean charged) {
		return new SaltatoryRules.Body(id, new Vec3(x, 1.6D, z), charged, true);
	}

	private static Optional<Integer> node(List<SaltatoryRules.Body> bodies, Set<Integer> passed) {
		return SaltatoryRules.node(EYE, EAST, SaltatoryRules.NODE_RANGE, bodies, passed).map(SaltatoryRules.Body::id);
	}

	@Test
	void theBestAlignedChargedBodyWinsANearerOneOnATie() {
		assertEquals(Optional.of(2), node(List.of(body(1, 6.0D, 1.0D, true), body(2, 8.0D, 0.0D, true)), Set.of()));
		assertEquals(Optional.of(3), node(List.of(body(4, 10.0D, 0.0D, true), body(3, 5.0D, 0.0D, true)), Set.of()));
	}

	@Test
	void anUnchargedOrPassedOrUnseenBodyOrOneOutsideTheConeIsIgnored() {
		assertEquals(Optional.empty(), node(List.of(body(1, 6.0D, 0.0D, false)), Set.of()));
		assertEquals(Optional.empty(), node(List.of(body(1, 6.0D, 0.0D, true)), Set.of(1)));
		assertEquals(Optional.empty(), node(List.of(new SaltatoryRules.Body(1, new Vec3(6.0D, 1.6D, 0.0D), true, false)), Set.of()));
		// A dot of 0.93 is outside the cone, 0.95 inside.
		double outside = Math.tan(Math.acos(0.93D));
		double inside = Math.tan(Math.acos(0.95D));
		assertEquals(Optional.empty(), node(List.of(body(1, 6.0D, 6.0D * outside, true)), Set.of()));
		assertEquals(Optional.of(1), node(List.of(body(1, 6.0D, 6.0D * inside, true)), Set.of()));
	}

	@Test
	void aNodeIsReachedOutToTwelveTimesReachAndNotBeyond() {
		assertEquals(Optional.of(1), node(List.of(body(1, 12.0D, 0.0D, true)), Set.of()));
		assertEquals(Optional.empty(), node(List.of(body(1, 12.1D, 0.0D, true)), Set.of()));
	}

	@Test
	void theLegRisesAShareOfItsLengthCappedAndRunsOnTwoAndAHalfPastTheNode() {
		Vec3 start = new Vec3(0.0D, 1.0D, 0.0D);
		SaltatoryRules.Leg leg = SaltatoryRules.leg(start, new Vec3(6.0D, 1.0D, 0.0D), false);
		assertEquals(0.9D, leg.rise(), 1.0E-9D);
		assertEquals(1.9D, leg.at(3.0D).y, 1.0E-9D, "the arc's midpoint rises 0.15 of the leg");
		SaltatoryRules.Leg longLeg = SaltatoryRules.leg(start, new Vec3(12.0D, 1.0D, 0.0D), false);
		assertEquals(1.5D, longLeg.rise(), 1.0E-9D, "capped at a block and a half");
		assertEquals(8.5D, leg.end().x, 1.0E-9D);
		assertEquals(1.0D, leg.end().y, 1.0E-9D);
		assertEquals(8.5D, leg.length(), 1.0E-9D);
		// Flattened to level unless the node is in the air.
		SaltatoryRules.Leg down = SaltatoryRules.leg(new Vec3(0.0D, 3.0D, 0.0D), new Vec3(4.0D, 1.0D, 0.0D), false);
		assertEquals(1.0D, down.end().y, 1.0E-9D);
		SaltatoryRules.Leg air = SaltatoryRules.leg(new Vec3(0.0D, 3.0D, 0.0D), new Vec3(4.0D, 1.0D, 0.0D), true);
		assertTrue(air.end().y < 1.0D);
		assertEquals(7.0D, leg.cut(1.0D).end().x, 1.0E-9D, "a wall in the overrun cuts it short");
	}

	@Test
	void theBodyMovesAtOneAndAHalfBlocksATickAtMost() {
		SaltatoryRules.Leg leg = SaltatoryRules.leg(new Vec3(0.0D, 1.0D, 0.0D), new Vec3(12.0D, 1.0D, 0.0D), false);
		double s = 0.0D;
		Vec3 at = leg.at(0.0D);
		int ticks = 0;
		while (s < leg.length()) {
			double next = SaltatoryRules.advance(leg, s);
			Vec3 to = leg.at(Math.min(next, leg.length()));
			Vec3 step = SaltatoryRules.step(at, to);
			assertTrue(step.length() <= SaltatoryRules.MAX_STEP + 1.0E-9D, "a step of " + step.length());
			if (next <= leg.chord()) assertEquals(SaltatoryRules.SPEED, to.distanceTo(leg.at(s)), 0.1D);
			at = at.add(step);
			s = next;
			ticks++;
		}
		assertTrue(ticks >= 10 && ticks <= 11, "a twelve-block leg and its overrun take " + ticks + " ticks");
		assertEquals(1.5D, SaltatoryRules.step(Vec3.ZERO, new Vec3(1.5D, 0.0D, 0.0D)).x, 1.0E-9D);
		assertEquals(1.5D, SaltatoryRules.step(Vec3.ZERO, new Vec3(9.0D, 0.0D, 0.0D)).length(), 1.0E-9D);
	}

	@Test
	void contactComesWithinEightTenthsOrOnPassingTheNode() {
		SaltatoryRules.Leg leg = SaltatoryRules.leg(Vec3.ZERO, new Vec3(6.0D, 0.0D, 0.0D), false);
		assertTrue(SaltatoryRules.contact(0.8D, leg, 1.0D, 0.0D));
		assertFalse(SaltatoryRules.contact(0.81D, leg, 1.0D, 0.0D));
		assertTrue(SaltatoryRules.contact(5.0D, leg, 6.0D, 1.4D), "passing the node's point on the leg is contact");
		assertFalse(SaltatoryRules.contact(5.0D, leg, 6.0D, 4.0D), "a body held back by a wall meets nothing");
		AABB a = new AABB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);
		assertEquals(0.0D, SaltatoryRules.gap(a, a.move(0.5D, 0.0D, 0.0D)), 1.0E-9D);
		assertEquals(0.5D, SaltatoryRules.gap(a, a.move(1.5D, 0.0D, 0.0D)), 1.0E-9D);
	}

	@Test
	void theNodeIsShovedAlongTheRunAndTheCasterLetGoAtNearHalfSpeed() {
		assertEquals(0.4D, SaltatoryRules.shove(EAST.scale(3.0D)).length(), 1.0E-9D);
		assertEquals(0.4D, SaltatoryRules.shove(EAST).x, 1.0E-9D);
		assertEquals(SaltatoryRules.SPEED * 0.45D, SaltatoryRules.release(EAST).x, 1.0E-9D);
	}

	@Test
	void aLegWithNoContactLetsGoAtFourteenTicks() {
		assertFalse(SaltatoryRules.legSpent(13));
		assertTrue(SaltatoryRules.legSpent(14));
	}

	@Test
	void noRunWhileRidingAsleepGlidingOrTravelling() {
		assertTrue(SaltatoryRules.mayRun(false, false, false, false));
		assertFalse(SaltatoryRules.mayRun(true, false, false, false));
		assertFalse(SaltatoryRules.mayRun(false, true, false, false));
		assertFalse(SaltatoryRules.mayRun(false, false, true, false));
		assertFalse(SaltatoryRules.mayRun(false, false, false, true));
	}

	@Test
	void legsCostThirtyThenFifteenInTheTopBand() {
		assertEquals(30.0D, SaltatoryRules.price(0), 1.0E-9D);
		assertEquals(15.0D, SaltatoryRules.price(1), 1.0E-9D);
		assertEquals(15.0D, SaltatoryRules.price(2), 1.0E-9D);
		assertEquals(10, SaltatoryRules.cadence(30.0D));
		assertEquals(5, SaltatoryRules.cadence(15.0D));
	}

	@Test
	void theChainClosesAtThreeNodesOrAThirteenTickGap() {
		assertTrue(SaltatoryRules.chains(1, 100L, 112L));
		assertFalse(SaltatoryRules.chains(1, 100L, 113L));
		assertTrue(SaltatoryRules.chains(2, 100L, 105L));
		assertFalse(SaltatoryRules.chains(3, 100L, 101L));
		assertFalse(SaltatoryRules.chains(0, 100L, 101L));
	}

	@Test
	void theContactLandsTwiceMasterySofterWhenDry() {
		assertEquals(2.0F, SaltatoryRules.damage(1.0D, 1.0D), 1.0E-6F);
		assertEquals(1.0F, SaltatoryRules.damage(1.0D, 0.5D), 1.0E-6F);
	}
}

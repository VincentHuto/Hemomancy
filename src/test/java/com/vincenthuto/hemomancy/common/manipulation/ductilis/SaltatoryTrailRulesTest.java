package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The signal run's look (blood moveset, stage 3): its nodes, the road ahead and the laid sheath, its flare and fray. */
class SaltatoryTrailRulesTest {
	@Test
	void nodesAreSpacedAlongTheLegWithOneAtEachEnd() {
		assertEquals(2, SaltatoryTrailRules.nodeCount(0.5D));
		assertEquals(2, SaltatoryTrailRules.nodeCount(1.4D));
		assertEquals(4, SaltatoryTrailRules.nodeCount(4.0D));
		assertEquals(11, SaltatoryTrailRules.nodeCount(13.0D));
		int count = SaltatoryTrailRules.nodeCount(14.5D);
		assertEquals(0.0D, SaltatoryTrailRules.nodeAt(0, count, 14.5D), 1.0E-9D);
		assertEquals(14.5D, SaltatoryTrailRules.nodeAt(count - 1, count, 14.5D), 1.0E-9D);
		for (int i = 1; i < count; i++) {
			double spacing = SaltatoryTrailRules.nodeAt(i, count, 14.5D) - SaltatoryTrailRules.nodeAt(i - 1, count, 14.5D);
			assertTrue(spacing <= SaltatoryTrailRules.NODE_SPACING + 1.0E-9D, "nodes no further apart than the spacing");
		}
	}

	@Test
	void nodesBehindTheRiderAreLaidAndNodesAheadAreRoad() {
		assertTrue(SaltatoryTrailRules.behind(2.0D, 3.0D));
		assertTrue(SaltatoryTrailRules.behind(3.0D, 3.0D));
		assertFalse(SaltatoryTrailRules.behind(4.2D, 3.0D));
	}

	@Test
	void theRideFollowsTheRunsPaceAndNeverOutlivesTheLegsLimit() {
		assertEquals(SaltatoryRules.SPEED, SaltatoryTrailRules.expectedRider(0.0D, 20.0D), 1.0E-9D);
		assertEquals(20.0D, SaltatoryTrailRules.expectedRider(30.0D, 20.0D), 1.0E-9D);
		assertEquals(0.0D, SaltatoryTrailRules.crossedAt(0.0D), 1.0E-9D);
		assertEquals(4.0D, SaltatoryTrailRules.crossedAt(5.0D * SaltatoryRules.SPEED), 1.0E-9D);
		assertEquals(12, SaltatoryTrailRules.rideTicks(14.5D));
		assertEquals(SaltatoryRules.LEG_LIMIT_TICKS, SaltatoryTrailRules.rideTicks(40.0D));
		assertTrue(SaltatoryTrailRules.riding(11.0D, 12));
		assertFalse(SaltatoryTrailRules.riding(12.0D, 12));
	}

	@Test
	void aCrossedNodeFlaresThenCools() {
		assertEquals(0.0F, SaltatoryTrailRules.nodeGlow(-0.5D));
		assertTrue(SaltatoryTrailRules.nodeGlow(0.0D) >= 0.99F);
		assertTrue(SaltatoryTrailRules.nodeGlow(1.0D) > SaltatoryTrailRules.nodeGlow(3.5D), "the flare cools");
		assertEquals(SaltatoryTrailRules.NODE_COOLED, SaltatoryTrailRules.nodeGlow(SaltatoryTrailRules.NODE_FLARE_TICKS), 1.0E-6F);
		assertEquals(SaltatoryTrailRules.NODE_COOLED, SaltatoryTrailRules.nodeGlow(30.0D), 1.0E-6F);
	}

	@Test
	void theContactFlaresAndTheSheathFraysAfterTheRide() {
		assertEquals(0.0F, SaltatoryTrailRules.contactFlare(-1.0D));
		assertTrue(SaltatoryTrailRules.contactFlare(1.5D) > 0.5F);
		assertEquals(0.0F, SaltatoryTrailRules.contactFlare(SaltatoryTrailRules.CONTACT_FLARE_TICKS));
		assertEquals(0.0F, SaltatoryTrailRules.fray(11.0D, 12));
		assertEquals(0.5F, SaltatoryTrailRules.fray(12.0D + SaltatoryTrailRules.FRAY_TICKS / 2.0D, 12), 1.0E-6F);
		assertEquals(1.0F, SaltatoryTrailRules.fray(40.0D, 12));
		// The cue outlives the longest ride and its fray.
		assertTrue(SaltatoryRun.CUE_TICKS >= SaltatoryRules.LEG_LIMIT_TICKS + SaltatoryTrailRules.FRAY_TICKS);
	}

	@Test
	void theSignalLeapsANodeAheadOfTheBody() {
		int count = SaltatoryTrailRules.nodeCount(7.0D);
		int core = SaltatoryTrailRules.coreNode(0.0D, count, 7.0D);
		assertTrue(SaltatoryTrailRules.nodeAt(core, count, 7.0D) >= SaltatoryRules.SPEED - 1.0E-6D, "the core is ahead of the body");
		assertTrue(SaltatoryTrailRules.coreNode(3.0D, count, 7.0D) > core, "it leaps on as the body follows");
		assertEquals(-1, SaltatoryTrailRules.coreNode(7.0D, count, 7.0D));
	}
}

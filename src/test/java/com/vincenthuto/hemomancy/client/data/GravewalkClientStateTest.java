package com.vincenthuto.hemomancy.client.data;

import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules.Phase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Closing review, finding 5: an onlooker's entry for a walker under the ground ends by itself, from the walk's own
 * length, so a walker whose end never reached this client (out of tracking, logged out, gone to another world) is drawn
 * again without the walk's last packet.
 */
class GravewalkClientStateTest {
	private static GravewalkClientState.Walk heard(Phase phase, long at) {
		return new GravewalkClientState.Walk(phase, at, 0.0F, 1.0F, at, GravewalkRules.forgetAfter(phase, at));
	}

	@Test
	void anEntryHoldsForTheWalksLongestEndThenLapses() {
		long at = 500L;
		for (Phase phase : new Phase[] { Phase.SINK, Phase.PASSAGE, Phase.LYING, Phase.RISING }) {
			GravewalkClientState.Walk walk = heard(phase, at);
			long until = GravewalkRules.forgetAfter(phase, at);
			assertFalse(walk.lapsed(at), phase + " lapsed the tick it was heard");
			assertFalse(walk.lapsed(at + GravewalkRules.longestFrom(phase)), phase + " lapsed before the walk could have ended");
			assertFalse(walk.lapsed(until), phase + " lapsed on its last kept tick");
			assertTrue(walk.lapsed(until + 1L), phase + " never lapsed with no word of its end");
		}
	}

	@Test
	void aClockBehindTheHearingIsAnotherWorlds() {
		assertTrue(heard(Phase.PASSAGE, 10_000L).lapsed(20L), "an earlier clock kept a walk from another world");
	}

	@Test
	void aWalkUnderTheGroundIsHiddenUntilItLapses() {
		GravewalkClientState.Walk lying = heard(Phase.LYING, 0L);
		assertTrue(lying.under());
		assertFalse(heard(Phase.RISING, 0L).under());
	}
}

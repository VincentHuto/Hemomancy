package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Current's web (blood moveset, stage 3): trunk before links, flare, dim and fray before the next pulse, live beads. */
class SynapticWebRulesTest {
	@Test
	void theTrunkStrikesBeforeTheLinksRunOut() {
		assertEquals(0.0D, SynapticWebRules.trunkReach(0.0D), 1.0E-9D);
		assertEquals(1.0D, SynapticWebRules.trunkReach(SynapticWebRules.TRUNK_END), 1.0E-9D);
		assertEquals(0.0D, SynapticWebRules.linkReach(SynapticWebRules.TRUNK_END), 1.0E-9D);
		assertTrue(SynapticWebRules.linkReach(1.5D) > 0.0D && SynapticWebRules.linkReach(1.5D) < 1.0D);
		assertEquals(1.0D, SynapticWebRules.linkReach(SynapticWebRules.LINKS_END), 1.0E-9D);
	}

	@Test
	void theWebFlaresHoldsDimAndFraysBeforeTheNextPulse() {
		assertEquals(0.0F, SynapticWebRules.flare(0.5D));
		assertTrue(SynapticWebRules.flare(2.5D) > 0.9F);
		assertEquals(0.0F, SynapticWebRules.flare(SynapticWebRules.FLARE_END));
		assertEquals(1.0F, SynapticWebRules.brightness(2.0D));
		assertEquals(SynapticWebRules.DIM_LEVEL, SynapticWebRules.brightness(SynapticWebRules.DIM_END), 1.0E-6F);
		assertEquals(0.0F, SynapticWebRules.brightness(SynapticWebRules.FRAY_END));
		assertEquals(0.0D, SynapticWebRules.fray(SynapticWebRules.DIM_END), 1.0E-9D);
		assertEquals(1.0D, SynapticWebRules.fray(SynapticWebRules.FRAY_END), 1.0E-9D);
		// The fray is done by the time the next pulse strings a clean web.
		assertEquals(SynapticCurrentRules.CADENCE, SynapticWebRules.FRAY_END);
		assertTrue(SynapticCurrentSculpting.WEB_CUE_TICKS >= SynapticWebRules.FRAY_END);
	}

	@Test
	void theTrunkKinksAlongItsLengthAndExtraLinksThin() {
		assertEquals(1, SynapticWebRules.kinks(0.5D));
		assertEquals(8, SynapticWebRules.kinks(7.0D));
		assertTrue(SynapticWebRules.linkShare(1) > SynapticWebRules.linkShare(2));
		assertTrue(SynapticWebRules.linkShare(2) > SynapticWebRules.linkShare(3));
		assertTrue(SynapticWebRules.linkShare(1) < 1.0D, "a link is thinner than the trunk");
		assertTrue(SynapticWebRules.FORK_AT < SynapticWebRules.REJOIN_AT);
	}

	@Test
	void aStruckBodyKeepsItsBeadForItsLiveTime() {
		assertTrue(SynapticWebRules.liveBead(100.0D, 100.0D));
		assertTrue(SynapticWebRules.liveBead(100.0D, 100.0D + SynapticCurrentRules.LIVE_TICKS - 1));
		assertFalse(SynapticWebRules.liveBead(100.0D, 100.0D + SynapticCurrentRules.LIVE_TICKS));
		assertFalse(SynapticWebRules.liveBead(100.0D, 99.0D));
	}
}

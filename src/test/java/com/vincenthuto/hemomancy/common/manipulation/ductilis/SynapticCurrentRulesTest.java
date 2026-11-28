package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Current, the Synaptic Jolt family's heavy (blood moveset, stage 3): its links, its strength, its gestures. */
class SynapticCurrentRulesTest {
	@Test
	void theRootGrowsWithItsLinksAndEachLinkTakesOne() {
		assertEquals(1.5D, SynapticCurrentRules.rootDamage(0), 1.0E-9D);
		assertEquals(2.0D, SynapticCurrentRules.rootDamage(1), 1.0E-9D);
		assertEquals(2.5D, SynapticCurrentRules.rootDamage(2), 1.0E-9D);
		assertEquals(3.0D, SynapticCurrentRules.rootDamage(3), 1.0E-9D);
		assertEquals(3.0D, SynapticCurrentRules.rootDamage(9), 1.0E-9D, "never more than three links");
		assertEquals(1.0D, SynapticCurrentRules.LINK_DAMAGE, 1.0E-9D);
	}

	@Test
	void aPulseCostsFifteenAndFiveALinkOrTenWithNoRoot() {
		assertEquals(10.0D, SynapticCurrentRules.price(false, 0), 1.0E-9D);
		assertEquals(15.0D, SynapticCurrentRules.price(true, 0), 1.0E-9D);
		assertEquals(30.0D, SynapticCurrentRules.price(true, 3), 1.0E-9D);
		assertEquals(10, SynapticCurrentRules.CADENCE);
	}

	@Test
	void onlyChargedSeenBodiesWithinFiveAreLinkedNearestFirstAndThreeAtMost() {
		List<SynapticCurrentRules.Near> near = List.of(
				new SynapticCurrentRules.Near(1, 4.0D, true, true),
				new SynapticCurrentRules.Near(2, 5.1D, true, true),
				new SynapticCurrentRules.Near(3, 1.0D, false, true),
				new SynapticCurrentRules.Near(4, 2.0D, true, false),
				new SynapticCurrentRules.Near(5, 2.5D, true, true),
				new SynapticCurrentRules.Near(6, 3.0D, true, true),
				new SynapticCurrentRules.Near(7, 3.5D, true, true));
		assertEquals(List.of(5, 6, 7), SynapticCurrentRules.links(near).stream().map(SynapticCurrentRules.Near::id).toList(),
				"5.1 away, uncharged, unseen and fourth-nearest bodies are not linked");
	}

	@Test
	void aStruckBodyIsLiveForTwentyTicks() {
		assertTrue(SynapticCurrentRules.live(100L, 120L));
		assertFalse(SynapticCurrentRules.live(100L, 121L));
		assertFalse(SynapticCurrentRules.live(-1L, 0L));
	}

	@Test
	void theAccentNeedsHalfStrengthAndTheStormThirtyTicks() {
		assertFalse(SynapticCurrentRules.accentTakes(14L));
		assertTrue(SynapticCurrentRules.accentTakes(15L));
		assertEquals(0.5D, SynapticCurrentRules.accentStrength(15L), 1.0E-9D);
		assertEquals(1.0D, SynapticCurrentRules.accentStrength(90L), 1.0E-9D);
		assertFalse(SynapticCurrentRules.stormTakes(29L));
		assertTrue(SynapticCurrentRules.stormTakes(30L));
		assertEquals(0.5D, SynapticCurrentRules.stormStrength(30L), 1.0E-9D);
		assertEquals(1.0D, SynapticCurrentRules.stormStrength(120L), 1.0E-9D);
	}
}

package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The surge cue carries the paroxysm's schools to onlookers as one mask in the visual packet's count. */
class HumoralCueTest {
	@Test
	void maskRoundTrips() {
		int mask = HumoralParoxysm.cueMask(List.of(EnumBloodTemper.FLAMMEUS, EnumBloodTemper.ANIMUS, EnumBloodTemper.LUX));
		assertEquals(Set.of(EnumBloodTemper.FLAMMEUS, EnumBloodTemper.ANIMUS, EnumBloodTemper.LUX),
				Set.copyOf(HumoralParoxysm.cueSchools(mask)));
		assertEquals(0, HumoralParoxysm.cueMask(List.of()));
		assertEquals(List.of(), HumoralParoxysm.cueSchools(0));
	}
}

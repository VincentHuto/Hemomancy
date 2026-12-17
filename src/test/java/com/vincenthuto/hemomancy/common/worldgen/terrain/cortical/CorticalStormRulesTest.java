package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CorticalStormRulesTest {
	@Test
	void presence_range() {
		assertEquals(1.0F, CorticalStormRules.presence(0));
		assertEquals(1.0F, CorticalStormRules.presence(900));
		float fading = CorticalStormRules.presence(1050);
		assertTrue(fading > 0.0F && fading < 1.0F, "presence should be easing out at 1,050 blocks: " + fading);
		assertEquals(0.0F, CorticalStormRules.presence(1200));
		assertEquals(0.0F, CorticalStormRules.presence(5000));
	}

	@Test
	void flash_double_flicker() {
		assertEquals(1.0F, CorticalStormRules.flashIntensity(0), 1.0E-6F);
		float dip = CorticalStormRules.flashIntensity(4);
		assertTrue(dip < CorticalStormRules.flashIntensity(0));
		assertTrue(dip < CorticalStormRules.flashIntensity(6), "the second flicker should rise out of the dip");
		assertEquals(0.0F, CorticalStormRules.flashIntensity(14));
		assertEquals(0.0F, CorticalStormRules.flashIntensity(-1));
	}

	@Test
	void fog_closes_without_a_pop() {
		assertEquals(0.0F, CorticalStormRules.fogClosure(1.5D));
		assertEquals(0.0F, CorticalStormRules.fogClosure(1.0D), 1.0E-6F);
		assertEquals(1.0F, CorticalStormRules.fogClosure(0.3D), 1.0E-6F);
		float last = 0.0F;
		for (double reach = 1.2D; reach >= 0.0D; reach -= 0.01D) {
			float now = CorticalStormRules.fogClosure(reach);
			assertTrue(now >= last && now - last < 0.05F, "fog jumped " + last + " to " + now + " at " + reach);
			last = now;
		}
	}
}

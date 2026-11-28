package com.vincenthuto.hemomancy.common.manipulation.lux;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hematic Flare's searchlight: what the flash is worth. How heat builds and is lost is {@link LuxFocusRulesTest}'s. */
class FlareBeamRulesTest {
	@Test
	void aColdBeamCannotFlash() {
		assertFalse(FlareBeamRules.mayFlash(FlareBeamRules.MIN_FLASH_HEAT - 0.01D));
		assertEquals(0.0F, FlareBeamRules.flash(0.1D));
		assertTrue(FlareBeamRules.mayFlash(FlareBeamRules.MIN_FLASH_HEAT));
	}

	@Test
	void theFlashRunsFromTwoToEightByHeat() {
		assertEquals(2.0F, FlareBeamRules.flash(FlareBeamRules.MIN_FLASH_HEAT), 1.0E-6F);
		assertEquals(8.0F, FlareBeamRules.flash(1.0D), 1.0E-6F);
		assertEquals(8.0F, FlareBeamRules.flash(4.0D), 1.0E-6F);
		assertTrue(FlareBeamRules.flash(0.65D) > 2.0F && FlareBeamRules.flash(0.65D) < 8.0F);
	}
}

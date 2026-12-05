package com.vincenthuto.hemomancy.client.screen.overlay;

import com.vincenthuto.hemomancy.config.HemoClientConfig.CrasisGaugeDisplay;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The mod's HUD hides with F1 and for spectators, like vanilla's status bars (cleanup audit VS-24 / A-25). */
class HudVisibilityRulesTest {
	@Test
	void hudHidesUnderF1AndForSpectators() {
		assertTrue(HudVisibilityRules.shows(false, false));
		assertFalse(HudVisibilityRules.shows(true, false), "F1 hides the HUD");
		assertFalse(HudVisibilityRules.shows(false, true), "a spectator has no blood bar");
	}

	@Test
	void theJarStandsInForTheMorphlingEffectIcon() {
		assertFalse(HudVisibilityRules.showsMorphlingEffectIcon(true), "the jar already shows the Morphling");
		assertTrue(HudVisibilityRules.showsMorphlingEffectIcon(false),
				"without the jar (no charm, HUD mode off) the vanilla icon is the only sign");
	}

	@Test
	void theCharmShowsTheBloodWhateverTheGauge() {
		assertTrue(HudVisibilityRules.showsCharmParts(true), "the charm shows the vessel, reserve and jar");
		assertFalse(HudVisibilityRules.showsCharmParts(false));
	}

	@Test
	void wristModeShowsNoDial() {
		assertFalse(HudVisibilityRules.showsDial(true, CrasisGaugeDisplay.WRIST), "the reading is on the wrist only");
	}

	@Test
	void hudAndBothShowTheDial() {
		assertTrue(HudVisibilityRules.showsDial(true, CrasisGaugeDisplay.HUD));
		assertTrue(HudVisibilityRules.showsDial(true, CrasisGaugeDisplay.BOTH));
	}

	@Test
	void noGaugeNoDial() {
		for (CrasisGaugeDisplay mode : CrasisGaugeDisplay.values()) assertFalse(HudVisibilityRules.showsDial(false, mode));
		assertFalse(HudVisibilityRules.showsAnything(false, false));
		assertTrue(HudVisibilityRules.showsAnything(false, true), "a dial alone still shows");
	}
}

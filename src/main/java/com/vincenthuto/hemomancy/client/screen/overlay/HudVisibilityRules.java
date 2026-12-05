package com.vincenthuto.hemomancy.client.screen.overlay;

import com.vincenthuto.hemomancy.config.HemoClientConfig;

/** When the mod's HUD layers draw: never under F1 (hide GUI), and never for a spectator, like vanilla's status bars. */
public final class HudVisibilityRules {
	private HudVisibilityRules() {
	}

	public static boolean shows(boolean hideGui, boolean spectator) {
		return !hideGui && !spectator;
	}

	/** The vessel, reserve and Morphling jar belong to the Vascularium Charm. */
	public static boolean showsCharmParts(boolean charm) {
		return charm;
	}

	/**
	 * The Crasis Gauge's dial belongs to the gauge, worn with or without the charm, and shows in the HUD only when the
	 * player has chosen it there ({@code HUD} or {@code BOTH}); by default the reading is on the wrist.
	 */
	public static boolean showsDial(boolean gauge, HemoClientConfig.CrasisGaugeDisplay mode) {
		return gauge && mode != HemoClientConfig.CrasisGaugeDisplay.WRIST;
	}

	public static boolean showsAnything(boolean charm, boolean dialShown) {
		return showsCharmParts(charm) || dialShown;
	}

	/** A Morphling's passive icon leaves vanilla's effect row while the hematic HUD's jar already shows it. */
	public static boolean showsMorphlingEffectIcon(boolean jarShown) {
		return !jarShown;
	}
}

package com.vincenthuto.hemomancy.common.manipulation.tenebris;

/**
 * Tenebris's one rule for shade (blood moveset, stage 3), as plain numbers: a place is in shade when its raw light is
 * {@link #MAX_LIGHT} or less, or when something synthetic darkens it (a Black Veil, an Eclipse Well, a hung field of
 * dark, a carried dome). {@link TenebrisShade} reads the level and asks this; every Tenebris reader asks
 * {@code TenebrisShade}. A full Phantasmal Bloodlust set lets the shade step land anywhere, and only the step.
 */
public final class ShadeRules {
	/** Raw light at or under this is shade: a clear night outdoors is (sky 15 less 11 darkening). */
	public static final int MAX_LIGHT = 7;

	private ShadeRules() {
	}

	/** Whether a place with {@code rawLight} is shade, {@code synthetic} saying whether something darkens it. */
	public static boolean dark(int rawLight, boolean synthetic) {
		return dark(rawLight, MAX_LIGHT, synthetic);
	}

	/** {@link #dark(int, boolean)} with another light limit, for an older reader that names its own. */
	public static boolean dark(int rawLight, int maxLight, boolean synthetic) {
		return synthetic || rawLight <= maxLight;
	}

	/** Whether the shade step may land at a place: shade, or anywhere with a full Phantasmal Bloodlust set. */
	public static boolean stepLanding(int rawLight, boolean synthetic, boolean phantasmal) {
		return phantasmal || dark(rawLight, synthetic);
	}

	/**
	 * How much the sky's light is darkened now, as the server works it out every tick: from the rain, the thunder and the
	 * time of day (0 to 1). A client works it out only when its level loads, so its own reading of the raw light keeps the
	 * hour the player logged in at; {@link TenebrisShade#rawLight} asks this instead.
	 */
	public static int skyDarken(float rain, float thunder, float timeOfDay) {
		double wet = 1.0D - rain * 5.0F / 16.0D;
		double storm = 1.0D - thunder * 5.0F / 16.0D;
		double sun = 0.5D + 2.0D * Math.max(-0.25D, Math.min(0.25D, Math.cos(timeOfDay * Math.PI * 2.0D)));
		return (int) ((1.0D - sun * wet * storm) * 11.0D);
	}

	/** Whether the slip holds at a place: shade only; no set lets it work in the light. */
	public static boolean slipHolds(int rawLight, boolean synthetic) {
		return dark(rawLight, synthetic);
	}
}

package com.vincenthuto.hemomancy.common.manipulation.lux;

/**
 * Hematic Flare under held Projection, as plain numbers: a beam of light swept like a searchlight. What it passes over
 * is Illuminated and outlined; held steady on one body it heats Lux's focus ({@link LuxFocusRules}), and the attack
 * button spends the heat as a blinding flash. Held to full heat on the focus and let go, it looses the White Verdict
 * down its line (blood moveset, stage 3).
 */
public final class FlareBeamRules {
	/** How far the beam reaches, as a multiple of the verb's reach, and how wide it is. */
	public static final double REACH_SCALE = 2.5D, RADIUS = 1.0D;
	/** Blood a pulse costs before the cost ledger: 40 mL a second. */
	public static final double BLOOD_PER_PULSE = 20.0D;
	/** How long a body the beam crossed stays Illuminated and outlined, and ticks before the beam marks it again. */
	public static final int ILLUMINATED_TICKS = 100, OUTLINE_TICKS = 80, MARK_LOCKOUT = 10;
	/** The least heat a flash needs. */
	public static final double MIN_FLASH_HEAT = 0.3D;
	/** The flash's damage at the least heat and at full, before Crimson Mastery, and how long it blinds. */
	public static final float MIN_FLASH = 2.0F, MAX_FLASH = 8.0F;
	public static final int BLIND_TICKS = 60, FLASH_ILLUMINATED_TICKS = 240;
	/**
	 * When the beam's hum loop (one 3 s file, 60 ticks) first plays, as the ignition sound ends, and how often it is played
	 * again: a little short, so it overlaps rather than gaps.
	 */
	public static final int HUM_START_TICKS = 18, HUM_LOOP_TICKS = 56;
	/** Ticks between flashes. */
	public static final int FLASH_COOLDOWN = 20;
	/** How fast the caster walks while sweeping, as a share of their pace. */
	public static final double PACE = 0.85D;

	// ── The White Verdict on release (blood moveset, stage 3) ──

	/** The least hold that may loose the Verdict, and the ticks at its end the beam must have rested on the focus. */
	public static final int VERDICT_MIN_HOLD = 20, VERDICT_FOCUS_TICKS = 10;
	/** The Verdict's own price, paid as one pulse of White Verdict; its band read at this cadence burns its R cast's 8. */
	public static final double VERDICT_PRICE = 735.0D;
	public static final int VERDICT_CADENCE = 80;
	/** The charge the released Verdict looses at: a full one. */
	public static final float VERDICT_CHARGE = 1.0F;

	private FlareBeamRules() {
	}

	public static boolean mayFlash(double heat) {
		return heat >= MIN_FLASH_HEAT;
	}

	/** The flash's damage for {@code heat}; nothing below the least heat. */
	public static float flash(double heat) {
		if (!mayFlash(heat)) return 0.0F;
		double t = (Math.min(1.0D, heat) - MIN_FLASH_HEAT) / (1.0D - MIN_FLASH_HEAT);
		return (float) (MIN_FLASH + (MAX_FLASH - MIN_FLASH) * t);
	}

	/**
	 * Whether the beam's release looses the White Verdict: a hold that was no quick release and lasted
	 * {@link #VERDICT_MIN_HOLD} ticks, the beam on the focus for each of its last {@link #VERDICT_FOCUS_TICKS}, the focus
	 * at full heat (which only the beam reaches) and still in the beam, and the Verdict known, available and off its
	 * cooldown. Anything short of that ends the beam quietly and keeps the heat.
	 */
	public static boolean loosesVerdict(int heldTicks, boolean quickRelease, int ticksOnFocus, double heat, boolean focusInBeam,
			boolean verdictReady) {
		return !quickRelease && heldTicks >= VERDICT_MIN_HOLD && ticksOnFocus >= VERDICT_FOCUS_TICKS
				&& LuxFocusRules.full(heat) && focusInBeam && verdictReady;
	}

	/** Whether the held beam is primed: the release would loose the Verdict if it were known and ready. For the look. */
	public static boolean primed(int ticksOnFocus, double heat) {
		return ticksOnFocus >= VERDICT_FOCUS_TICKS && LuxFocusRules.full(heat);
	}
}

package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;

/**
 * Tenebris blood woken (ground blood, stage 3): its numbers and the pure maths of its three reactions. Slight turns the
 * pool to shade: it counts as synthetic dark for Tenebris's own moves while it lies turned, Veils its spiller while they
 * stand in it and Obscures what enemy stands in it once a gap; middle raises a low dark field over the pool, and every
 * enemy it takes loses the spiller as its target and cannot take them again until the field sinks; major tears shadows
 * loose for the nearest enemies, each clinging to its body's eyes, wounding it in pulses and keeping the spiller from it
 * for its whole life.
 *
 * <p>Sight is taken, not dimmed: within four blocks nothing breaks a body's perception ({@code SchoolStateRules.canPerceive}),
 * so the field and the shadows take the target away directly and refuse it back. A boss is never blinded.
 */
public final class TenebrisWakingRules {
	private TenebrisWakingRules() {
	}

	/** Slight: how long the pool lies as shade, how often it Obscures what stands in it, and how long that lasts. */
	public static final int SHADE_TICKS = 160;
	public static final int SHADE_GAP = 20;
	public static final int TOUCH_OBSCURED = 120;
	/**
	 * How long the shade Veils its spiller each visit they stand in it: a little over two visits, so it holds unbroken
	 * while they stay and lifts soon after they step out.
	 */
	public static final int HOST_VEILED = 25;

	/** Middle: how long the dark field stands, how far it reaches, how often it looks for enemies come into it, and how many it takes. */
	public static final int FIELD_TICKS = 60;
	public static final double FIELD_REACH = SympathyRules.REACH;
	public static final int FIELD_SCAN_GAP = 10;
	public static final int FIELD_MOST = SympathyRules.MAX_TARGETS;

	/** Major: how long a shadow clings, and how many pulses it wounds its body in, one every {@link #PULSE_GAP}. */
	public static final int SHADOW_TICKS = 120;
	public static final int PULSES = 6;
	public static final int PULSE_GAP = SHADOW_TICKS / PULSES;
	/** How long the Obscured a shadow lays lasts; it is laid again on each pulse. */
	public static final int SHADOW_OBSCURED = 40;

	/** The most fields and shadows one spiller keeps at once; past it the oldest is let go. */
	public static final int MOST_FIELDS = 8;
	public static final int MOST_SHADOWS = 8;

	/** How long each look lasts on a client. */
	public static final int TURN_LOOK_TICKS = 26, TOUCH_LOOK_TICKS = 18;

	/** One pulse of a shadow torn out of a pool of {@code ml}: the major's damage shared over its pulses. */
	public static float pulse(float ml) {
		return SympathyRules.majorDamage(ml) / PULSES;
	}

	/** How many shadows a pool of {@code ml} tears loose. */
	public static int shadows(float ml) {
		return SympathyRules.majorTargets(ml);
	}

	/** Whether a shadow {@code age} ticks into its cling, having pulsed {@code done} times, pulses now. */
	public static boolean pulsesNow(long age, int done) {
		return done < PULSES && age >= (long) (done + 1) * PULSE_GAP;
	}

	/** Whether a field {@code age} ticks old looks for enemies come into it now (it looked as it rose). */
	public static boolean scansNow(long age) {
		return age > 0 && age % FIELD_SCAN_GAP == 0;
	}

	// ── The looks' cues ──

	/** The turn's (and the field's) count, by the pool's facing (its 3D data value): 1 to 6. */
	public static int facingCue(int facing) {
		return 1 + Math.floorMod(facing, 6);
	}

	/** The facing (its 3D data value) a turn's count carries. */
	public static int facingOf(int count) {
		return Math.floorMod(count - 1, 6);
	}

	/** {@code WOKEN_SHADE}'s count for Obscured laid on a body standing in the shade. */
	public static final int TOUCH_CUE = 7;

	/** Whether a {@code WOKEN_SHADE} count is a body touched rather than the turn. */
	public static boolean touchCue(int count) {
		return count == TOUCH_CUE;
	}
}

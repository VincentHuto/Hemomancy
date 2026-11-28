package com.vincenthuto.hemomancy.common.manipulation.lux;

/**
 * Lux's focus (blood moveset, stage 3), as plain numbers: the one body a caster is heating, fed by three slots. The
 * searchlight's beam builds heat on it to full; the glint and the pane's returned hits warm it, but never past
 * {@link #FEED_CAP}, so only the beam can ready the White Verdict; a melee striker glared by the pane always takes the
 * focus. Heat waits {@link #AFTERGLOW_TICKS} after its last feed, then falls away.
 */
public final class LuxFocusRules {
	/** Ticks of beam on the focus from cold to full heat. */
	public static final int BEAM_FULL_TICKS = 50;
	/** Full heat: only beam ticks reach it. */
	public static final double FULL = 1.0D;
	/** The most the glint's and the pane's feeds may bring the focus to. */
	public static final double FEED_CAP = 0.7D;
	/** What a glint on a lit body and a returned hit add. */
	public static final double GLINT_FEED = 0.12D, RETURN_FEED = 0.2D;
	/** The heat a melee striker glared by the pane starts the focus at. */
	public static final double MELEE_TAKE = 0.35D;
	/** Ticks after the last feed before heat starts to fall, and how fast it falls after that (twice the beam's build). */
	public static final int AFTERGLOW_TICKS = 20;
	public static final double DECAY_PER_TICK = 2.0D / BEAM_FULL_TICKS;
	/** Below this the focus is cold: a feed to another body takes the focus. */
	public static final double COLD = 0.1D;
	/** A focus further than this from its caster is lost. */
	public static final double LOST_RANGE = 32.0D;

	private LuxFocusRules() {
	}

	/** What fed the focus. */
	public enum Feed {
		BEAM, GLINT, RETURN
	}

	/** What a feed came to: whether it landed on the focus (taking it if it was cold) and the heat after it. */
	public record Fed(boolean landed, double heat) {
	}

	/** The heat {@code ticksSinceFed} after a feed left it at {@code heat}: held through the afterglow, then falling. */
	public static double decayed(double heat, long ticksSinceFed) {
		double held = clamp(heat);
		long falling = ticksSinceFed - AFTERGLOW_TICKS;
		return falling <= 0L ? held : Math.max(0.0D, held - falling * DECAY_PER_TICK);
	}

	public static boolean cold(double heat) {
		return heat < COLD;
	}

	/**
	 * One feed of {@code kind} to a body: on the focus ({@code onFocus}, or no focus at all) it adds its share; to another
	 * body it takes the focus, from nothing, only while the focus is cold, and is otherwise lost with the heat unchanged.
	 */
	public static Fed feed(Feed kind, boolean onFocus, double heat) {
		double now = clamp(heat);
		if (onFocus) return new Fed(true, add(kind, now));
		if (cold(now)) return new Fed(true, add(kind, 0.0D));
		return new Fed(false, now);
	}

	/** {@code heat} with one feed of {@code kind} added: the beam to full, the others never past the feed cap. */
	public static double add(Feed kind, double heat) {
		double now = clamp(heat);
		return switch (kind) {
			case BEAM -> Math.min(FULL, now + 1.0D / BEAM_FULL_TICKS);
			case GLINT -> now >= FEED_CAP ? now : Math.min(FEED_CAP, now + GLINT_FEED);
			case RETURN -> now >= FEED_CAP ? now : Math.min(FEED_CAP, now + RETURN_FEED);
		};
	}

	/** Whether {@code heat} is full: the beam alone has brought it there. */
	public static boolean full(double heat) {
		return heat >= FULL - 1.0E-9D;
	}

	private static double clamp(double heat) {
		return Double.isFinite(heat) ? Math.max(0.0D, Math.min(FULL, heat)) : 0.0D;
	}
}

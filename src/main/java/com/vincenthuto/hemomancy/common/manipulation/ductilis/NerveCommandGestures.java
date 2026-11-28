package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;

/**
 * The Command family's gestures on its one heavy hold (blood moveset, stage 3: Hematic Rebuke's family), as plain
 * numbers. At the press the first commandable body on the line is read. Let go inside the quick window, or at any time
 * while no puppet has been taken, and the read body is Rebuked. From the end of the quick window, with Sanguine
 * Marionette unlocked, the read body becomes the puppet, steered from the aim; its own entry is paid once at the taking
 * and once for every further stretch of puppet hold. The accent seals the puppet with Hematic Impressment; before there
 * is a puppet it is refused, unpaid.
 */
public final class NerveCommandGestures {
	/** What letting go of the hold does. */
	public enum Release {
		/** Nothing was read: nothing happens and nothing is paid. */
		NOTHING,
		/** No puppet was taken: the read body is Rebuked. */
		REBUKE,
		/** A puppet was steered: it is let go, and Marionette's stop cooldown starts. */
		LET_GO
	}

	/** The read reaches this far. */
	public static final double READ_RANGE = 24.0D;
	/** Ticks between the hold's pulses; the reading itself is free. */
	public static final int CADENCE = 5;
	/** Ticks of puppet hold each Marionette payment buys, and the price of one before the cost ledger. */
	public static final int MARIONETTE_PAY_TICKS = 20;
	public static final double MARIONETTE_ML = 50.0D;
	/** The walking pace while the hold steers. */
	public static final double PACE = 0.6D;
	/** The Disrupted levels a hit the puppet lands charges its victim with (the Conductive Mark's tag until 2026-11-27). */
	public static final int PUPPET_CHARGE_LEVELS = 1;

	private NerveCommandGestures() {
	}

	/** Whether a hold {@code heldTicks} old is still inside the quick window: a release there Rebukes. */
	public static boolean inWindow(long heldTicks) {
		return heldTicks >= 0L && MovesetTuning.quickRelease((int) Math.min(Integer.MAX_VALUE, heldTicks));
	}

	/** Whether the read body may be taken as the puppet at {@code heldTicks}: past the window, Marionette unlocked, a body that may be. */
	public static boolean takesPuppet(long heldTicks, boolean marionetteKnown, boolean availableForMarionette) {
		return !inWindow(heldTicks) && marionetteKnown && availableForMarionette;
	}

	/** Whether a puppet held {@code puppetTicks} owes Marionette its next payment now: at the taking, then every stretch. */
	public static boolean marionetteDue(long puppetTicks) {
		return puppetTicks >= 0L && puppetTicks % MARIONETTE_PAY_TICKS == 0L;
	}

	/** How many Marionette payments a puppet hold of {@code puppetTicks} ticks makes (0 with no puppet). */
	public static int marionettePayments(long puppetTicks) {
		return puppetTicks <= 0L ? 0 : (int) ((puppetTicks - 1L) / MARIONETTE_PAY_TICKS) + 1;
	}

	/** What letting go does, given whether a body was read and whether it became the puppet. */
	public static Release release(boolean read, boolean puppet) {
		if (puppet) return Release.LET_GO;
		return read ? Release.REBUKE : Release.NOTHING;
	}

	/** Whether the accent may seal: only a puppet. */
	public static boolean accentTakes(boolean puppet) {
		return puppet;
	}
}

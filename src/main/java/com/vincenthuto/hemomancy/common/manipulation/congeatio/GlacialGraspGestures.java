package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;

/**
 * The Glacial Grasp family's gestures on the one heavy hold (blood moveset, stage 3), as plain numbers. The family takes
 * no variant: every unlocked form rides a gesture of the hand. Let go inside the quick window ({@link MovesetTuning}'s
 * one window for every family) and Cryogenic Pulse bursts round the caster, aimless. Held, the hand forms and holds as
 * it always has, and its accent squeezes. Let go at full grip without a squeeze and the Rimebound Sentence passes the
 * hold on, caging the body after the hand opens. A release between the window and full grip only opens the hand.
 *
 * <p>The quick window is counted from the press; full grip from the grip's own counter, which a Set body starts at the
 * formed hand.
 */
public final class GlacialGraspGestures {
	/** What letting go of the hand does. */
	public enum Gesture {
		/** Let go inside the quick window: Cryogenic Pulse, the nova round the caster. */
		PULSE,
		/** Let go between the window and full grip, or after a squeeze: the hand opens and nothing more. */
		OPEN,
		/** Let go at full grip with no squeeze: the Rimebound Sentence on the held body. */
		SENTENCE
	}

	/** The form a quick release bursts, and the gesture table names: Cryogenic Pulse. */
	public static final String PULSE_OWNER = "cryogenic_pulse";
	/** The form a full grip passes the hold to, and the gesture table names: the Rimebound Sentence. */
	public static final String SENTENCE_OWNER = "rimebound_sentence";

	private GlacialGraspGestures() {
	}

	/** Whether a hold {@code pressTicks} old is still inside the quick window. A hold not on record ({@code -1}) is not. */
	public static boolean inWindow(int pressTicks) {
		return MovesetTuning.quickRelease(pressTicks);
	}

	/** The grip counter a hand starts at on its body: formed at once on a Set body, else from nothing. */
	public static int startGrip(boolean set) {
		return set ? GlacialGraspRules.FORM_TICKS : 0;
	}

	/** The grip counter at which the hand holds full and the Sentence may pass the hold on. */
	public static int fullGrip() {
		return GlacialGraspRules.FORM_TICKS + GlacialGraspRules.FULL_GRIP_TICKS;
	}

	/**
	 * What a release {@code pressTicks} after the press does, with the hand {@code gripTicks} on its body (0 with no
	 * body) and {@code squeezed} true when the accent already closed it.
	 */
	public static Gesture release(int pressTicks, int gripTicks, boolean squeezed) {
		if (squeezed) return Gesture.OPEN;
		if (inWindow(pressTicks)) return Gesture.PULSE;
		return gripTicks >= fullGrip() ? Gesture.SENTENCE : Gesture.OPEN;
	}

	/** Whether the hand may act on its body yet: never inside the quick window, where a release is the pulse's. */
	public static boolean acts(int pressTicks) {
		return !inWindow(pressTicks);
	}
}

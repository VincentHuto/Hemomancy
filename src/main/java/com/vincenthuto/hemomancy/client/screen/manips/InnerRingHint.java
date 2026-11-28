package com.vincenthuto.hemomancy.client.screen.manips;

/**
 * What a pick on the radial's inner ring does now, for its tooltip (weapon forms in the moveset, 2026-11-28: the verb key
 * is gone, and the inner ring's verbs and Living Staff move the Staff through its grips and conjure the cell hands). It
 * mirrors {@code VerbSelection.choose} and {@code VerbSelection.pickStaff}; the server decides, this only says. Pure: no
 * client class, so it is tested on the JVM.
 */
public final class InnerRingHint {
	static final String PREFIX = "screen.hemomancy.radial_choose_manip.inner.";

	/** What is in the main hand, as the inner ring reads it. */
	public enum Hand {
		/** The Living Staff, held open. */
		STAFF_OPEN,
		/** The Living Staff, held as a weapon. */
		STAFF_WEAPON,
		/** One of the Staff's weapon forms. */
		FORM,
		/** Nothing. */
		EMPTY,
		/** The cell hand of the verb being asked about. */
		SAME_HAND,
		/** The other verb's cell hand. */
		OTHER_HAND,
		/** Anything else. */
		OTHER
	}

	private InnerRingHint() {
	}

	/**
	 * The hand, read in the order the server reads it: a form first, then the Staff by its grip, then a cell hand (the
	 * verb's own or the other's), then an empty hand.
	 *
	 * @param sameVerbHand whether the cell hand held is the verb's own; ignored without one
	 */
	public static Hand hand(boolean form, boolean staff, boolean openGrip, boolean cellHand, boolean sameVerbHand,
			boolean empty) {
		if (form) return Hand.FORM;
		if (staff) return openGrip ? Hand.STAFF_OPEN : Hand.STAFF_WEAPON;
		if (cellHand) return sameVerbHand ? Hand.SAME_HAND : Hand.OTHER_HAND;
		return empty ? Hand.EMPTY : Hand.OTHER;
	}

	/** The line a verb's slice adds: what picking that verb does with {@code hand} held. Its {@code %s} is the verb. */
	public static String verbKey(Hand hand) {
		return PREFIX + switch (hand) {
			case STAFF_OPEN, STAFF_WEAPON -> "verb.staff";
			case FORM -> "verb.form";
			case EMPTY -> "verb.conjure";
			case SAME_HAND -> "verb.dismiss";
			case OTHER_HAND -> "verb.turn";
			case OTHER -> "verb.set";
		};
	}

	/** The line the Living Staff's slice adds: what picking it does with {@code hand} held. */
	public static String staffKey(Hand hand) {
		return PREFIX + switch (hand) {
			case STAFF_OPEN -> "staff.weapon_grip";
			case STAFF_WEAPON -> "staff.dismiss";
			case FORM -> "staff.back";
			case SAME_HAND, OTHER_HAND -> "staff.from_hand";
			case EMPTY, OTHER -> "staff.conjure";
		};
	}
}

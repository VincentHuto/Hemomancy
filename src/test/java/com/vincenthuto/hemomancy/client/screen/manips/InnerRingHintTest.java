package com.vincenthuto.hemomancy.client.screen.manips;

import com.vincenthuto.hemomancy.client.screen.manips.InnerRingHint.Hand;
import com.vincenthuto.hemomancy.support.EnglishText;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The inner ring's tooltips follow the spec's tables (weapon forms in the moveset, 2026-11-28). */
class InnerRingHintTest {
	@Test
	void theHandIsReadAsTheServerReadsIt() {
		assertEquals(Hand.FORM, InnerRingHint.hand(true, false, false, false, false, false), "a form comes first");
		assertEquals(Hand.STAFF_OPEN, InnerRingHint.hand(false, true, true, false, false, false));
		assertEquals(Hand.STAFF_WEAPON, InnerRingHint.hand(false, true, false, false, false, false));
		assertEquals(Hand.SAME_HAND, InnerRingHint.hand(false, false, false, true, true, false));
		assertEquals(Hand.OTHER_HAND, InnerRingHint.hand(false, false, false, true, false, false));
		assertEquals(Hand.EMPTY, InnerRingHint.hand(false, false, false, false, false, true));
		assertEquals(Hand.OTHER, InnerRingHint.hand(false, false, false, false, false, false));
	}

	/** A verb opens the grip with the Staff (a form first goes back); without it, it conjures, turns or dismisses its hand. */
	@Test
	void aVerbSaysWhatItDoesToTheHand() {
		assertEquals(InnerRingHint.verbKey(Hand.STAFF_OPEN), InnerRingHint.verbKey(Hand.STAFF_WEAPON),
				"a verb opens the grip whichever grip the Staff is in");
		Set<String> keys = new HashSet<>();
		for (Hand hand : Hand.values()) keys.add(InnerRingHint.verbKey(hand));
		assertEquals(6, keys.size(), "the form, an empty hand, the same hand, the other hand and anything else differ");
		for (String key : keys) assertTrue(EnglishText.of(key).contains("%s"), key + " does not name the verb");
	}

	/** The Living Staff: open grip to weapon grip, weapon grip dismissed, a form back to the Staff, else conjured. */
	@Test
	void theStaffSaysWhatItDoesToTheGrip() {
		assertEquals(InnerRingHint.staffKey(Hand.EMPTY), InnerRingHint.staffKey(Hand.OTHER));
		assertEquals(InnerRingHint.staffKey(Hand.SAME_HAND), InnerRingHint.staffKey(Hand.OTHER_HAND));
		Set<String> keys = new HashSet<>();
		for (Hand hand : Hand.values()) keys.add(InnerRingHint.staffKey(hand));
		assertEquals(5, keys.size());
		for (String key : keys) EnglishText.of(key);
	}
}

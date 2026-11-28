package com.vincenthuto.hemomancy.common.init;

import com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialGraspGestures;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMoveRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetGesture;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetGesture.Gesture;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.support.EnglishText;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The gesture tables (blood moveset, stage 3, closing pass): each line is a lang key, each input fits its slot, and
 * where a family's play code names its forms through a constant the table reads the same one (the Glacial Grasp, the
 * Updraft), so the Staff Cradle cannot say one form while play casts another.
 */
class MovesetGestureInitTest {
	private static List<MovesetGesture> all() {
		List<MovesetGesture> rows = new ArrayList<>();
		MovesetGestureInit.all().values().forEach(rows::addAll);
		rows.addAll(MovesetGestureInit.PLAIN_GUARD);
		rows.addAll(MovesetGestureInit.PLAIN_MOVE);
		return rows;
	}

	private static String owner(String kit, MovesetSlot slot, Gesture gesture) {
		List<String> owners = MovesetGestureInit.of(kit).stream()
				.filter(row -> row.slot() == slot && row.gesture() == gesture).map(MovesetGesture::ownerId).toList();
		assertEquals(1, owners.size(), kit + " " + gesture + " should have one owner: " + owners);
		return owners.getFirst();
	}

	@Test
	void everyLineAndInputIsALangKeyAndEveryLineIsItsOwn() {
		Set<String> seen = new HashSet<>();
		Map<String, String> wrong = new TreeMap<>();
		for (MovesetGesture row : all()) {
			if (!seen.add(row.lineKey())) wrong.put(row.lineKey(), "two gestures share one line");
			try {
				assertFalse(EnglishText.of(row.lineKey()).isBlank());
			} catch (AssertionError missing) {
				wrong.put(row.lineKey(), "missing from en_us.json");
			}
		}
		assertEquals(Map.of(), wrong);
		for (Gesture gesture : Gesture.values()) EnglishText.of(gesture.langKey());
		Stream.of("moveset.hemomancy.gesture_row", "moveset.hemomancy.gesture_row.or", "moveset.hemomancy.gesture_locked",
				"moveset.hemomancy.gesture_locked.form").forEach(EnglishText::of);
	}

	@Test
	void anInputBelongsToItsSlot() {
		assertThrows(IllegalArgumentException.class,
				() -> new MovesetGesture(MovesetSlot.LIGHT, Gesture.ACCENT, "owner", "line"));
		assertThrows(IllegalArgumentException.class,
				() -> new MovesetGesture(MovesetSlot.HEAVY, Gesture.PRESS, "owner", "line"));
		assertTrue(Gesture.PRESS_BACK.press() && !Gesture.KEY_HOLD.press());
		for (MovesetGesture row : all()) assertTrue(row.gesture().fits(row.slot()), row.toString());
	}

	/** The Glacial Grasp's quick release and full grip are the forms its Sculpting casts, read from the same constants. */
	@Test
	void theGraspsGesturesAreTheFormsItsHandCasts() {
		assertEquals(GlacialGraspGestures.PULSE_OWNER, owner("glacial_grasp", MovesetSlot.HEAVY, Gesture.QUICK_RELEASE));
		assertEquals(GlacialGraspGestures.SENTENCE_OWNER, owner("glacial_grasp", MovesetSlot.HEAVY, Gesture.FULL_CHARGE));
		assertEquals("glacial_grasp", owner("glacial_grasp", MovesetSlot.HEAVY, Gesture.HOLD));
		assertEquals("glacial_grasp", owner("glacial_grasp", MovesetSlot.HEAVY, Gesture.ACCENT));
	}

	/** The Updraft's presses and hold are the jets its move lights, each paid by the form its rules name. */
	@Test
	void theUpdraftsGesturesAreTheJetsItsMoveLights() {
		assertEquals(UpdraftMoveRules.Form.SCALDING.owner, owner("scalding_updraft", MovesetSlot.MOVE, Gesture.PRESS));
		assertEquals(UpdraftMoveRules.Form.SOARING.owner, owner("scalding_updraft", MovesetSlot.MOVE, Gesture.PRESS_UP));
		assertEquals(UpdraftMoveRules.Form.EXPULSIVE.owner, owner("scalding_updraft", MovesetSlot.MOVE, Gesture.PRESS_SNEAKING));
		assertEquals(UpdraftMoveRules.HANG_OWNER, owner("scalding_updraft", MovesetSlot.MOVE, Gesture.KEY_HOLD));
		Set<String> named = new HashSet<>();
		MovesetGestureInit.of("scalding_updraft").forEach(row -> named.add(row.ownerId()));
		for (UpdraftMoveRules.Form form : UpdraftMoveRules.Form.values()) {
			assertTrue(named.contains(form.owner), "the Updraft lights " + form + ", which no gesture names");
		}
	}
}

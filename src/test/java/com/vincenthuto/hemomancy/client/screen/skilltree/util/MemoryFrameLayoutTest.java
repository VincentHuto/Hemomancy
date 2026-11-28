package com.vincenthuto.hemomancy.client.screen.skilltree.util;

import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryFrameLayout.Kind;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryFrameLayout.Piece;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryFrameLayout.Rect;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryFrameLayout.Side;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryFrameLayout.Tone;
import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.Role;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The moveset icon frames' rules: which frame for which role, where each slot's notch sits, and the sizes at each scale. */
class MemoryFrameLayoutTest {
	/** Every box the frames are laid in: the Reliquary's icons from 60 percent (8) to full (16), and 18 for the outset ring. */
	private static final int MIN_BOX = 8, MAX_BOX = 18;

	@Test
	void eachRoleWearsItsOwnFrame() {
		assertEquals(Kind.FAMILY, MemoryFrameLayout.kind(Optional.of(Role.FAMILY)));
		assertEquals(Kind.KEY_ONLY, MemoryFrameLayout.kind(Optional.of(Role.CASTS)));
		assertEquals(Kind.SCHOOL, MemoryFrameLayout.kind(Optional.of(Role.SCHOOL)));
		assertEquals(Kind.TOOL, MemoryFrameLayout.kind(Optional.of(Role.TOOL)));
		assertEquals(Kind.NONE, MemoryFrameLayout.kind(Optional.empty()));
		for (Role role : Role.values()) assertNotEquals(Kind.NONE, MemoryFrameLayout.kind(Optional.of(role)), role.name());
	}

	@Test
	void eachSlotHasItsOwnSide() {
		Set<Side> sides = EnumSet.noneOf(Side.class);
		for (MovesetSlot slot : MovesetSlot.values()) sides.add(MemoryFrameLayout.side(slot));
		assertEquals(MovesetSlot.values().length, sides.size(), "no two slots share a side");
		assertEquals(Side.TOP, MemoryFrameLayout.side(MovesetSlot.LIGHT));
		assertEquals(Side.RIGHT, MemoryFrameLayout.side(MovesetSlot.HEAVY));
		assertEquals(Side.BOTTOM, MemoryFrameLayout.side(MovesetSlot.GUARD));
		assertEquals(Side.LEFT, MemoryFrameLayout.side(MovesetSlot.MOVE));
	}

	@Test
	void aFamilyHasANotchForEverySlotItFillsAndNoOther() {
		Rect box = new Rect(0, 0, 16, 16);
		for (MovesetSlot slot : MovesetSlot.values()) {
			List<Piece> one = MemoryFrameLayout.pieces(Kind.FAMILY, EnumSet.of(slot), false, box);
			List<Rect> notches = one.stream().filter(p -> p.tone() == Tone.BONE_PALE).map(Piece::rect).toList();
			assertEquals(List.of(MemoryFrameLayout.notch(box, slot)), notches, slot.name());
		}
		assertEquals(0, MemoryFrameLayout.pieces(Kind.FAMILY, Set.of(), false, box).stream()
				.filter(p -> p.tone() == Tone.BONE_PALE).count(), "a weapon form fills no slot itself and shows no notch");
		assertEquals(4, MemoryFrameLayout.pieces(Kind.FAMILY, EnumSet.allOf(MovesetSlot.class), false, box).stream()
				.filter(p -> p.tone() == Tone.BONE_PALE).count());
	}

	@Test
	void notchesSitApartFromTheBracketAtEverySize() {
		for (int s = MIN_BOX; s <= MAX_BOX; s++) {
			Rect box = new Rect(0, 0, s, s);
			List<Rect> bracket = MemoryFrameLayout.pieces(Kind.FAMILY, Set.of(), false, box).stream()
					.filter(p -> p.tone() == Tone.BONE).map(Piece::rect).toList();
			assertEquals(8, bracket.size(), "four corners of two arms at " + s);
			for (MovesetSlot slot : MovesetSlot.values()) {
				Rect notch = MemoryFrameLayout.notch(box, slot);
				assertTrue(notch.w() >= 2 || notch.h() >= 2, "a notch is at least two pixels long at " + s);
				Rect grown = new Rect(notch.x() - (notch.w() > 1 ? 1 : 0), notch.y() - (notch.h() > 1 ? 1 : 0),
						notch.w() + (notch.w() > 1 ? 2 : 0), notch.h() + (notch.h() > 1 ? 2 : 0));
				for (Rect arm : bracket) assertFalse(grown.overlaps(arm), slot + " notch touches the bracket at " + s);
				assertInside(box, notch);
			}
			assertTrue(MemoryFrameLayout.geometry(s).arm() >= 2, "a bracket arm stays two pixels at " + s);
		}
	}

	@Test
	void theFamilyFrameLeavesTheIconsMiddleClear() {
		for (int s = MIN_BOX; s <= MAX_BOX; s++) {
			Rect box = new Rect(0, 0, s, s);
			Rect middle = new Rect(1, 1, s - 2, s - 2);
			for (Piece piece : MemoryFrameLayout.pieces(Kind.FAMILY, EnumSet.allOf(MovesetSlot.class), false, box)) {
				assertFalse(piece.rect().overlaps(middle), "only the box's edge line is drawn at " + s + ": " + piece);
			}
		}
	}

	@Test
	void theTemperPipIsOnePixelOnTheBracketsBottomRightPoint() {
		for (int s = MIN_BOX; s <= MAX_BOX; s++) {
			Rect box = new Rect(3, 5, s, s);
			List<Rect> pips = MemoryFrameLayout.pieces(Kind.FAMILY, Set.of(), false, box).stream()
					.filter(p -> p.tone() == Tone.TEMPER).map(Piece::rect).toList();
			assertEquals(List.of(new Rect(box.right() - 1, box.bottom() - 1, 1, 1)), pips);
		}
	}

	@Test
	void aFamilyWithFormsWearsThePlateInPlaceOfItsTopRightBracket() {
		Rect box = new Rect(0, 0, 10, 10);
		List<Piece> pieces = MemoryFrameLayout.pieces(Kind.FAMILY, Set.of(), true, box);
		assertEquals(6, pieces.stream().filter(p -> p.tone() == Tone.BONE).count(), "three brackets left");
		Rect plate = pieces.stream().filter(p -> p.tone() == Tone.IRON).map(Piece::rect).findFirst().orElseThrow();
		assertEquals(box.right(), plate.right(), "the plate sits in the top right corner");
		assertEquals(box.y(), plate.y());
		assertTrue(plate.w() >= 3 && plate.w() % 2 == 1, "an odd plate centres its cross");
		assertEquals(5, MemoryFrameLayout.geometry(16).plate());
		for (int s = MIN_BOX; s <= MAX_BOX; s++) {
			Rect at = new Rect(0, 0, s, s);
			for (Piece piece : MemoryFrameLayout.formsMark(at)) assertInside(at, piece.rect());
			assertTrue(MemoryFrameLayout.geometry(s).plate() * 2 <= s, "the plate keeps to a corner at " + s);
		}
	}

	@Test
	void aKeyOnlyMemoryHasARoundRimAndAKeyTabAtTheBottom() {
		for (int s = MIN_BOX; s <= MAX_BOX; s++) {
			Rect box = new Rect(0, 0, s, s);
			List<Rect> rim = MemoryFrameLayout.rim(box);
			Set<Long> pixels = new HashSet<>();
			for (Rect run : rim) {
				assertInside(box, run);
				for (int x = run.x(); x < run.right(); x++) pixels.add(((long) x << 32) | run.y());
			}
			// Round: no corner pixel, and left-right symmetric.
			assertFalse(pixels.contains(0L), "the rim leaves the corner bare at " + s);
			for (long p : pixels) {
				int x = (int) (p >> 32), y = (int) p;
				assertTrue(pixels.contains(((long) (s - 1 - x) << 32) | y), "the rim is symmetric at " + s);
			}
			Rect tab = MemoryFrameLayout.keyTab(box);
			assertEquals(box.bottom() + 1, tab.bottom(), "the tab reaches one pixel below the box at " + s);
			assertEquals(box.x() * 2 + box.w(), tab.x() * 2 + tab.w(), "the tab is centred at " + s);
			assertTrue(tab.w() >= 3, "the tab stays three pixels wide at " + s);
		}
	}

	@Test
	void theKindsDifferInWhatTheyDraw() {
		Rect box = new Rect(0, 0, 8, 8);
		List<Piece> family = MemoryFrameLayout.pieces(Kind.FAMILY, EnumSet.of(MovesetSlot.LIGHT), false, box);
		List<Piece> key = MemoryFrameLayout.pieces(Kind.KEY_ONLY, Set.of(), false, box);
		List<Piece> tool = MemoryFrameLayout.pieces(Kind.TOOL, Set.of(), false, box);
		assertNotEquals(family, key);
		assertTrue(tool.stream().allMatch(p -> p.tone() == Tone.BONE_SHADE), "the tool keeps its old bone frame");
		assertEquals(new Rect(-1, -1, 10, 1), tool.get(0).rect(), "one pixel outside the icon, as before");
		assertEquals(List.of(), MemoryFrameLayout.pieces(Kind.SCHOOL, Set.of(), false, box), "a school move is its letter");
	}

	@Test
	void slotLettersAreWholePixelsAndTheRowFitsTheDrawer() {
		for (int gui = 1; gui <= 4; gui++) {
			for (int socket = 6; socket <= 12; socket++) {
				int pixels = MemoryFrameLayout.letterPixels(socket, gui);
				assertTrue(pixels >= 1);
				assertTrue(7 * pixels <= socket * gui + gui, "the letter is no taller than its socket (" + socket + ", " + gui + ")");
				int room = MemoryFrameLayout.letterRoom(socket, gui);
				assertTrue(room * gui >= 6 * pixels, "the letter's room holds it");
				int first = MemoryFrameLayout.rowSocketX(0, 0, socket, 2, gui);
				int third = MemoryFrameLayout.rowSocketX(0, 2, socket, 2, gui);
				assertEquals(room, first, "the first socket stands after its letter");
				assertTrue(third + socket <= Math.round(socket / 0.75F * 6), "three sockets and their letters fit a drawer row");
			}
		}
		// The review size: a 6 pixel socket at GUI scale 3 has a letter two screen pixels to a font pixel.
		assertEquals(2, MemoryFrameLayout.letterPixels(6, 3));
	}

	@Test
	void theCrestPathIsDocumented() {
		assertEquals("textures/gui/moveset_crest/blood_needle.png", MemoryFrameLayout.crestPath("blood_needle"));
	}

	private static void assertInside(Rect box, Rect r) {
		assertTrue(r.x() >= box.x() && r.y() >= box.y() && r.right() <= box.right() && r.bottom() <= box.bottom(), r + " in " + box);
	}
}

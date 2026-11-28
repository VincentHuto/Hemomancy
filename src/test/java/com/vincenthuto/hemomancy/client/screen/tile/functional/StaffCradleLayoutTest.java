package com.vincenthuto.hemomancy.client.screen.tile.functional;

import com.vincenthuto.hemomancy.client.screen.tile.functional.StaffCradleLayout.Rect;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.vincenthuto.hemomancy.support.EnglishText;
import com.vincenthuto.hemomancy.support.ResourceReader;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Staff Cradle's screen fits the smallest window it must (1280 by 720 at GUI scale 3) and the larger ones, every
 * region stays in its column without crowding another, the menu's slots sit where the screen draws them, and the
 * screen's fixed English fits the room the layout gives it. The left column is the moveset choice (the Tempers, the
 * chosen Temper's heavy families, the highlighted family's variants, its status), with no count of the radial's slots;
 * the right shows what the Staff does, laid out as the controls: the light and heavy strikes as the mouse's two buttons,
 * the guard under the right one beside the sneak key, the movement along the bottom.
 */
class StaffCradleLayoutTest {
	/** GUI-scaled screen sizes: 1280 by 720 at scales 2 and 3, 1920 by 1080 at scale 4. */
	private static final int[][] SCREENS = {{640, 360}, {426, 240}, {480, 270}};
	private static final Rect PANEL = new Rect(0, 0, StaffCradleLayout.PANEL_W, StaffCradleLayout.PANEL_H);

	@Test
	void thePanelFitsAtGuiScalesTwoToFour() {
		for (int[] screen : SCREENS) {
			assertTrue(StaffCradleLayout.fits(screen[0], screen[1]), "fits " + screen[0] + "x" + screen[1]);
			int left = StaffCradleLayout.left(screen[0]), top = StaffCradleLayout.top(screen[1]);
			assertTrue(left >= 0 && top >= 0);
			assertTrue(left + StaffCradleLayout.PANEL_W <= screen[0] && top + StaffCradleLayout.PANEL_H <= screen[1]);
		}
		assertFalse(StaffCradleLayout.fits(320, 180), "a 1280 by 720 window at scale 4 is too small for any station");
	}

	@Test
	void theThreeColumnsSitSideBySideInsideThePanel() {
		List<Rect> columns = List.of(StaffCradleLayout.LEFT, StaffCradleLayout.CENTRE, StaffCradleLayout.RIGHT);
		for (Rect column : columns) assertTrue(column.inside(PANEL), column + " inside the panel");
		for (int a = 0; a < columns.size(); a++)
			for (int b = a + 1; b < columns.size(); b++)
				assertFalse(columns.get(a).overlaps(columns.get(b)), columns.get(a) + " clear of " + columns.get(b));
		// The Staff stands in the middle of the middle column, and the moveset's column is the widest.
		assertTrue(StaffCradleLayout.RIGHT.w() > StaffCradleLayout.LEFT.w(), "the moveset's text gets the most room");
		assertEquals(StaffCradleLayout.CENTRE.x() + StaffCradleLayout.CENTRE.w() / 2, StaffCradleLayout.STAFF_CX);
	}

	@Test
	void theMenusSlotsAreWhereTheScreenDrawsThem() {
		assertEquals(StaffCradleLayout.FITTING_X, StaffCradleMenu.FITTING_X);
		assertEquals(StaffCradleLayout.FITTING_Y, StaffCradleMenu.FITTING_Y);
		assertEquals(StaffCradleLayout.INVENTORY_LEFT, StaffCradleMenu.INVENTORY_LEFT);
		assertEquals(StaffCradleLayout.INVENTORY_TOP, StaffCradleMenu.INVENTORY_TOP);
		Rect fitting = StaffCradleLayout.fittingSlot();
		assertTrue(fitting.inside(StaffCradleLayout.STAFF), "the fitting slot sits in the Staff's room");
		assertTrue(fitting.x() >= StaffCradleLayout.STAFF_CX + 24, "beside the head, clear of the widest crest");
		assertTrue(fitting.y() <= StaffCradleLayout.STAFF_TOP + 8, "level with the head");
		assertTrue(StaffCradleLayout.TITLE_Y + StaffCradleLayout.LINE <= StaffCradleLayout.STAFF.y(), "the title clears the room");
		List<Rect> inventory = StaffCradleLayout.inventorySlots();
		assertEquals(36, inventory.size());
		for (Rect slot : inventory) {
			// The well is drawn one pixel round the slot.
			Rect well = new Rect(slot.x() - 1, slot.y() - 1, 18, 18);
			assertTrue(well.inside(StaffCradleLayout.CENTRE), well + " inside the middle column");
			assertTrue(well.y() >= StaffCradleLayout.STAFF.bottom(), well + " under the Staff");
		}
	}

	@Test
	void theTallestStaffStandsInsideItsRoom() {
		float height = StaffCradleLayout.STAFF_MODEL_PIXELS / 16.0F * StaffCradleLayout.staffScale();
		assertTrue(StaffCradleLayout.STAFF_FOOT - height >= StaffCradleLayout.STAFF.y(), "the Staff's head stays in its room");
		assertTrue(StaffCradleLayout.STAFF.inside(StaffCradleLayout.CENTRE));
		// Large: it takes most of the middle column's height above the inventory.
		assertTrue(height >= 96.0F, "the Staff is drawn large: " + height);
	}

	@Test
	void theTempersStandInAGridAtTheTopOfTheLeftColumn() {
		assertEquals(EnumBloodTemper.values().length + 1, StaffCradleLayout.TEMPERS, "the eight Tempers and plain blood");
		for (int a = 0; a < StaffCradleLayout.TEMPERS; a++) {
			Rect cell = StaffCradleLayout.temperCell(a);
			assertTrue(cell.inside(StaffCradleLayout.LEFT), cell + " inside the left column");
			assertTrue(cell.y() >= StaffCradleLayout.TEMPER_HEADER_Y + StaffCradleLayout.LINE + 2, "under the header");
			// The active Temper's vein is drawn a pixel under its cell, so a row's cells keep that pixel clear of the next.
			Rect marked = new Rect(cell.x(), cell.y(), cell.w(), cell.h() + 1);
			for (int b = a + 1; b < StaffCradleLayout.TEMPERS; b++) {
				assertFalse(marked.overlaps(StaffCradleLayout.temperCell(b)), "Temper cells " + a + " and " + b + " stand apart");
			}
			assertTrue(marked.bottom() + 2 <= StaffCradleLayout.TEMPER_NAME_Y, "the Temper's name line clears the grid");
		}
		assertEquals(StaffCradleLayout.TEMPERS - 1, StaffCradleLayout.PLAIN_BLOOD, "plain blood comes last");
		assertTrue(StaffCradleLayout.TEMPER_NAME_Y + StaffCradleLayout.LINE + 2 <= StaffCradleLayout.HEAVY_HEADER_Y);
		assertTrue(StaffCradleLayout.HEAVY_HEADER_Y + StaffCradleLayout.LINE + 2 <= StaffCradleLayout.FAMILY_Y);
	}

	@Test
	void theHeavyFamiliesVariantsAndStatusStackWithoutOverlap() {
		for (int families = 0; families <= StaffCradleLayout.FAMILIES; families++) {
			for (int variants = 0; variants <= StaffCradleLayout.VARIANTS; variants++) {
				List<Rect> cells = new java.util.ArrayList<>();
				for (int index = 0; index < families; index++) cells.add(StaffCradleLayout.familyCell(index));
				int header = StaffCradleLayout.variantHeaderY(families);
				Rect area = StaffCradleLayout.familyArea(families);
				assertTrue(area.inside(StaffCradleLayout.LEFT) && area.bottom() + 1 <= header, "the families clear the variants' header");
				for (Rect cell : cells) {
					assertTrue(cell.inside(area), cell + " in the families' area");
					assertTrue(cell.bottom() + 1 < header, cell + " and its heavy vein above the variants' header");
				}
				for (int index = 0; index < variants; index++) {
					Rect cell = StaffCradleLayout.variantCell(families, index);
					assertTrue(cell.inside(StaffCradleLayout.LEFT), cell + " inside the left column");
					assertTrue(cell.y() >= header + StaffCradleLayout.LINE + 2, "under the variants' header");
					assertTrue(cell.bottom() + 1 <= StaffCradleLayout.statusY(families, variants), "above the status");
					cells.add(cell);
				}
				for (int a = 0; a < cells.size(); a++)
					for (int b = a + 1; b < cells.size(); b++)
						assertFalse(cells.get(a).overlaps(cells.get(b)), cells.get(a) + " clear of " + cells.get(b));
				int lines = StaffCradleLayout.statusLines(families, variants);
				assertTrue(lines >= 1, families + " families and " + variants + " variants leave a status line");
				assertTrue(StaffCradleLayout.statusY(families, variants) + lines * StaffCradleLayout.LINE_PITCH
						<= StaffCradleLayout.LEFT.bottom(), "the status stays in the column");
			}
		}
		// One family row at least, so a Temper with none has its line; three at most.
		assertEquals(1, StaffCradleLayout.familyRows(0));
		assertEquals(StaffCradleLayout.FAMILY_ROWS, StaffCradleLayout.familyRows(40));
		assertEquals(0, StaffCradleLayout.variantRows(0));
		assertTrue(StaffCradleLayout.statusLines(1, 2) >= 5, "a usual Temper leaves room for its status");
	}

	@Test
	void theMovesetIsLaidOutAsTheControls() {
		assertTrue(StaffCradleLayout.MAP_TITLE_Y + StaffCradleLayout.LINE + 2 <= StaffCradleLayout.NOTE_Y, "the note under the heading");
		assertTrue(StaffCradleLayout.NOTE_Y + StaffCradleLayout.NOTE_LINES * StaffCradleLayout.LINE_PITCH <= StaffCradleLayout.MAP_TOP,
				"the note clears the map");
		Rect light = StaffCradleLayout.slotCell(StaffCradleLayout.LIGHT);
		Rect heavy = StaffCradleLayout.slotCell(StaffCradleLayout.HEAVY);
		Rect guard = StaffCradleLayout.slotCell(StaffCradleLayout.GUARD);
		Rect move = StaffCradleLayout.slotCell(StaffCradleLayout.MOVE);
		Rect sneak = StaffCradleLayout.sneakKey();
		Rect seam = StaffCradleLayout.mouseSeam();
		// The mouse: the light strike its left button, the heavy its right, side by side with the seam between.
		assertEquals(light.y(), heavy.y(), "the two buttons sit level");
		assertEquals(light.w(), heavy.w(), "the two buttons are the same size");
		assertTrue(light.right() <= seam.x() && seam.right() <= heavy.x(), "the seam runs between the buttons");
		assertTrue(seam.w() >= 2, "the seam is wide enough for the wheel");
		// The guard under the right button (sneak and the right button), the sneak key under the left beside it.
		assertEquals(heavy.x(), guard.x(), "the guard sits under the heavy strike");
		assertTrue(guard.y() >= heavy.bottom(), "and below it");
		assertEquals(light.x(), sneak.x(), "the sneak key sits under the light strike");
		assertEquals(guard.y(), sneak.y(), "level with the guard");
		assertTrue(sneak.right() <= guard.x(), "beside the guard, not over it");
		// The movement key along the bottom, the map's whole width.
		assertTrue(move.y() >= guard.bottom() && move.y() >= sneak.bottom(), "the movement runs along the bottom");
		assertEquals(StaffCradleLayout.RIGHT.x(), move.x());
		assertEquals(StaffCradleLayout.RIGHT.w(), move.w());
		List<Rect> cells = List.of(light, heavy, guard, move, sneak, seam);
		for (int a = 0; a < cells.size(); a++) {
			Rect cell = cells.get(a);
			assertTrue(cell.inside(new Rect(StaffCradleLayout.RIGHT.x(), StaffCradleLayout.RIGHT.y(), StaffCradleLayout.RIGHT.w(),
					StaffCradleLayout.RIGHT.h() - 1)), cell + " inside the right column, clear of its foot");
			for (int b = a + 1; b < cells.size(); b++) assertFalse(cell.overlaps(cells.get(b)), cell + " clear of " + cells.get(b));
		}
		for (int index = StaffCradleLayout.LIGHT; index <= StaffCradleLayout.MOVE; index++) {
			Rect cell = StaffCradleLayout.slotCell(index);
			Rect icon = StaffCradleLayout.cellIcon(cell);
			assertTrue(icon.inside(cell), "the icon well sits in cell " + index);
			assertTrue(StaffCradleLayout.cellTitleWidth(index) >= 30, "the title has room beside the icon in cell " + index);
			int textTop = cell.y() + StaffCradleLayout.cellTextY(index);
			int lines = StaffCradleLayout.cellLines(index);
			assertTrue(lines > StaffCradleLayout.NAME_LINES, "a cell has a line for the gestures under the name");
			assertTrue(textTop - cell.y() + lines * (StaffCradleLayout.LINE + 1) <= cell.h(), "cell " + index + "'s lines fit it");
			assertTrue(3 + StaffCradleLayout.cellTextWidth(index) <= cell.w() - 1, "cell " + index + "'s text stays inside it");
			if (index != StaffCradleLayout.MOVE) {
				assertTrue(textTop >= icon.bottom(), "the text runs under the icon in cell " + index);
			} else {
				assertTrue(3 + StaffCradleLayout.cellTextWidth(index) <= icon.x() - cell.x(), "the movement's text runs beside its icon");
			}
		}
	}

	/** Every memory's name fits a cell of the map in its two lines, no word broken, so the map never cuts a name short. */
	@Test
	void everyMemorysNameFitsTheMapsCells() {
		JsonObject lang = ResourceReader.asset("lang/en_us.json");
		int width = StaffCradleLayout.cellTextWidth(StaffCradleLayout.LIGHT);
		int checked = 0;
		for (Map.Entry<String, JsonElement> entry : lang.entrySet()) {
			if (!entry.getKey().matches("hemomancy\\.manipulation\\.[a-z0-9_]+")) continue;
			String name = entry.getValue().getAsString();
			if (name.contains("%")) continue;
			checked++;
			for (String word : name.split(" ")) assertTrue(width(word) <= width, word + " in " + name + " fits a line");
			assertTrue(wrap(name, width) <= StaffCradleLayout.NAME_LINES, name + " fits " + StaffCradleLayout.NAME_LINES + " lines");
		}
		assertTrue(checked > 100, "the memories' names were read: " + checked);
	}

	private static int wrap(String text, int width) {
		int lines = 1, line = 0;
		for (String word : text.split(" ")) {
			int add = line == 0 ? width(word) : width(" " + word);
			if (line > 0 && line + add > width) {
				lines++;
				line = width(word);
			} else {
				line += add;
			}
		}
		return lines;
	}

	@Test
	void theScreensOwnEnglishFitsItsRoom() {
		// Nothing on the screen counts the radial's slots: the Cradle sets the Staff, the Reliquary the radial.
		for (String gone : List.of("ring", "ring_count", "known", "socket_unused")) {
			assertFalse(ResourceReader.asset("lang/en_us.json").has("screen.hemomancy.staff_cradle." + gone), gone + " is gone");
		}
		// The left column: its headers, every Temper's name (and plain blood's) under the grid, the short lines that stand
		// in for an empty family row.
		int left = StaffCradleLayout.textWidth(StaffCradleLayout.LEFT);
		for (String header : List.of("temper_header", "heavy_header", "variants_header", "plain_short", "no_heavy_short")) {
			assertFits("screen.hemomancy.staff_cradle." + header, left);
		}
		for (EnumBloodTemper temper : EnumBloodTemper.values()) {
			assertFits("blood_temper.hemomancy." + temper.name().toLowerCase(Locale.ROOT), left);
		}
		assertFits("hud.hemomancy.moveset.plain_blood", left);
		// The status's fixed lines wrap between words into the lines a usual Temper leaves.
		for (String status : List.of("plain_blood_line", "no_heavy_known", "heavy_unchosen", "not_yet_active")) {
			String english = EnglishText.of("screen.hemomancy.staff_cradle." + status);
			for (String word : english.split(" ")) assertTrue(width(word) <= left, word + " fits a status line");
			assertTrue(wrap(english, left) <= 4, english + " fits four status lines");
		}
		// The right column: what the Staff does, and the note that it stays and the radial is elsewhere.
		int right = StaffCradleLayout.textWidth(StaffCradleLayout.RIGHT);
		assertFits("screen.hemomancy.staff_cradle.map_title", right);
		String note = EnglishText.of("screen.hemomancy.staff_cradle.map_note");
		assertTrue(wrap(note, right) <= StaffCradleLayout.NOTE_LINES, note + " fits " + StaffCradleLayout.NOTE_LINES + " lines");
		for (String slot : List.of("light", "heavy", "guard")) {
			assertFits("screen.hemomancy.staff_cradle.map." + slot, StaffCradleLayout.cellTitleWidth(StaffCradleLayout.LIGHT));
		}
		// The movement's title follows the key cap with the movement key's name (Left Control by default) on it.
		int cap = width("Left Control") + 8 + 4;
		assertFits("screen.hemomancy.staff_cradle.map.move",
				StaffCradleLayout.cellTitleWidth(StaffCradleLayout.MOVE) + StaffCradleLayout.CELL_TITLE_X - 3 - cap);
		assertFits("screen.hemomancy.staff_cradle.map.sneak", StaffCradleLayout.half() - 4);
		assertTrue(width("Left Shift") + 8 <= StaffCradleLayout.half() - 10, "the sneak key's cap fits beside the guard");
		int text = StaffCradleLayout.cellTextWidth(StaffCradleLayout.LIGHT);
		// Where an answer comes from takes the cell's lines under the name: two at most, no word broken.
		for (String source : List.of("family", "school", "plain", "weapon")) {
			String english = EnglishText.of("screen.hemomancy.staff_cradle.source_line." + source);
			for (String word : english.split(" ")) assertTrue(width(word) <= text, word + " fits a line of a cell");
			assertTrue(wrap(english, text) <= StaffCradleLayout.TALL_LINES - StaffCradleLayout.NAME_LINES, english);
		}
		assertTrue(width(EnglishText.of("screen.hemomancy.staff_cradle.degree").replace("%s", "10")) <= text);
		assertFits("hud.hemomancy.moveset.plain_blood", text);
		// Every word of a gesture's input fits a line, so a cell's gestures wrap between words, never inside one.
		for (String gesture : List.of("tap", "tap_again", "quick_release", "hold", "release", "full_charge", "accent", "press",
				"press_up", "press_sneaking", "press_back", "press_again", "key_hold")) {
			for (String word : EnglishText.of("moveset.hemomancy.gesture." + gesture).split(" ")) {
				assertTrue(width(word) <= text, word + " fits a line of a cell");
			}
		}
		// The fitting's label is centred under its slot, inside the middle column.
		Rect fitting = StaffCradleLayout.fittingSlot();
		int half = Math.min(StaffCradleLayout.CENTRE.right() - (fitting.x() + fitting.w() / 2), fitting.x() + fitting.w() / 2 - StaffCradleLayout.STAFF_CX) - 2;
		assertFits("screen.hemomancy.staff_cradle.fitting", half * 2);
	}

	private static void assertFits(String key, int room) {
		String english = EnglishText.of(key);
		assertTrue(width(english) <= room, key + " (\"" + english + "\", " + width(english) + " px) fits " + room + " px");
	}

	/** Vanilla's default font advance for each character: most are six pixels, the narrow ones less. */
	private static final Map<Character, Integer> NARROW = narrow();

	private static Map<Character, Integer> narrow() {
		Map<Character, Integer> widths = new HashMap<>();
		for (char c : "!.,:;|i'".toCharArray()) widths.put(c, 2);
		for (char c : "l`".toCharArray()) widths.put(c, 3);
		for (char c : " It[]()\"".toCharArray()) widths.put(c, 4);
		for (char c : "fk<>{}*".toCharArray()) widths.put(c, 5);
		for (char c : "@~".toCharArray()) widths.put(c, 7);
		widths.put('·', 2);
		return widths;
	}

	static int width(String text) {
		int width = 0;
		for (char c : text.toCharArray()) width += NARROW.getOrDefault(c, 6);
		return width;
	}
}

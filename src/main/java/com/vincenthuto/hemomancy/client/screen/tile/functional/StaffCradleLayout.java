package com.vincenthuto.hemomancy.client.screen.tile.functional;

import java.util.ArrayList;
import java.util.List;

/**
 * Where everything on the Staff Cradle's screen sits (2026-11-27, the moveset at the Cradle), in panel pixels from the
 * panel's top left. Pure: no game classes, so the layout test can hold it to the smallest window it must fit. Three
 * columns: on the left the Staff's moveset choice (the eight Tempers and plain blood, then the chosen Temper's heavy
 * families, then the highlighted family's variants and a few lines of status); in the middle the Living Staff drawn
 * large, the fitting slot beside its head and the inventory under it; on the right what the Staff does with that choice,
 * its four slots laid out as the controls are (the mouse's two buttons, the guard under the right one beside the sneak
 * key, the movement key along the bottom).
 *
 * <p>The middle column is only as wide as the inventory, so the side columns get the rest: the controls map's text is
 * the widest thing on the screen and is given the most room. The left column's sections stack: the heavy families take
 * one to {@link #FAMILY_ROWS} rows, and the variants and the status follow straight under them.
 *
 * <p>The panel is 420 by 236, so it fits a 1280 by 720 window at GUI scale 3 (426 by 240) and everything larger: 1280
 * by 720 at scale 2 and 1920 by 1080 at scale 4. The menu's slot positions are this layout's {@link #FITTING_X},
 * {@link #FITTING_Y}, {@link #INVENTORY_LEFT} and {@link #INVENTORY_TOP}.
 */
public final class StaffCradleLayout {
	public static final int PANEL_W = 420;
	public static final int PANEL_H = 236;
	public static final int PADDING = 6;
	public static final int LINE = 9;
	/** A text line's pitch: a line and a pixel between. */
	public static final int LINE_PITCH = LINE + 1;

	// ── Columns ──
	public static final int GUTTER = 3;
	public static final Rect LEFT = new Rect(PADDING, PADDING, 86, PANEL_H - PADDING * 2);
	public static final Rect CENTRE = new Rect(LEFT.right() + GUTTER, PADDING, 166, PANEL_H - PADDING * 2);
	public static final Rect RIGHT = new Rect(CENTRE.right() + GUTTER, PADDING, PANEL_W - PADDING - CENTRE.right() - GUTTER,
			PANEL_H - PADDING * 2);
	/** Text in a side column starts this far in from its edge. */
	public static final int TEXT_INSET = 4;

	// ── Centre: the title, the Staff with the fitting beside its head, the inventory ──
	public static final int TITLE_Y = 6;
	/** The Staff stands on this point, its head reaching up to {@link #STAFF_TOP}. */
	public static final int STAFF_CX = CENTRE.x() + CENTRE.w() / 2;
	public static final int STAFF_FOOT = 146;
	public static final int STAFF_TOP = 22;
	/** The fitting slot's top left: inside the Staff's room, level with the head and clear of the widest crest. */
	public static final int FITTING_X = STAFF_CX + 30;
	public static final int FITTING_Y = 26;
	/** The tallest Staff model, a fitting's crest included, in model pixels: it must stand inside the Staff's room. */
	public static final float STAFF_MODEL_PIXELS = 32.0F;
	public static final Rect STAFF = new Rect(CENTRE.x(), STAFF_TOP - 4, CENTRE.w(), STAFF_FOOT - STAFF_TOP + 6);
	public static final int INVENTORY_LEFT = STAFF_CX - 81;
	public static final int INVENTORY_TOP = 152;
	public static final int HOTBAR_GAP = 58;
	public static final int SLOT = 18;

	// ── Left: the moveset choice ──
	public static final int ICON = 16;
	public static final int CELL = 18;
	/** The Temper section's header line ("Temper"). */
	public static final int TEMPER_HEADER_Y = 6;
	/** The eight Tempers, in their enum order, then plain blood: {@link #TEMPERS} cells, three a row. */
	public static final int TEMPERS = 9;
	public static final int PLAIN_BLOOD = TEMPERS - 1;
	public static final int TEMPER_COLUMNS = 3;
	public static final int TEMPER_Y = 18;
	public static final int TEMPER_PITCH_X = 22;
	public static final int TEMPER_PITCH_Y = 19;
	/** Under the grid: the name of the Temper being read, and whether it is the Staff's. */
	public static final int TEMPER_NAME_Y = TEMPER_Y + 2 * TEMPER_PITCH_Y + CELL + 3;
	/** The heavy section's header ("Heavy"), a rule above it. */
	public static final int HEAVY_HEADER_Y = TEMPER_NAME_Y + LINE + 4;
	public static final int FAMILY_Y = HEAVY_HEADER_Y + LINE + 2;
	public static final int FAMILY_COLUMNS = 4;
	public static final int FAMILY_PITCH = 20;
	/** The most rows of heavy families shown; a Temper knows fewer than {@link #FAMILIES} families with a heavy. */
	public static final int FAMILY_ROWS = 3;
	public static final int FAMILIES = FAMILY_COLUMNS * FAMILY_ROWS;
	public static final int VARIANT_COLUMNS = 4;
	public static final int VARIANT_ROWS = 2;
	public static final int VARIANTS = VARIANT_COLUMNS * VARIANT_ROWS;
	/** Between a section's last row and the next section's header. */
	public static final int SECTION_GAP = 3;

	// ── Right: what the Staff does, laid out as the controls ──
	/** The right column's heading ("What your Staff does"). */
	public static final int MAP_TITLE_Y = 6;
	/** Under it, dim: the Staff keeps this until changed here, and the radial is the Reliquary's. */
	public static final int NOTE_Y = 19;
	public static final int NOTE_LINES = 3;
	/**
	 * The moveset map (the owner's input map): the light strike and the heavy strike side by side as the mouse's two
	 * buttons, the guard under the heavy strike with the sneak key beside it (sneak and the right button), the movement
	 * along the bottom as the movement key.
	 */
	public static final int MAP_TOP = 52;
	public static final int MAP_GAP = 4;
	/** The light strike, the heavy strike and the guard: a title, the icon in the top right corner, four lines of text. */
	public static final int TALL_H = 61;
	public static final int MOVE_H = 46;
	/** Slot indices in the map, in the moveset panel's order. */
	public static final int LIGHT = 0, HEAVY = 1, GUARD = 2, MOVE = 3;
	/** In a slot's cell: the input glyph and the slot's name on the title line, then the text lines under it. */
	public static final int CELL_TITLE_Y = 3;
	public static final int CELL_TITLE_X = 12;
	public static final int TALL_TEXT_Y = 21;
	public static final int TALL_LINES = 4;
	public static final int MOVE_TEXT_Y = 16;
	public static final int MOVE_LINES = 3;
	/** The memory's name takes at most this many of a cell's lines; its gestures take the rest. */
	public static final int NAME_LINES = 2;

	private StaffCradleLayout() {
	}

	/** Whether the panel fits a GUI-scaled screen of {@code width} by {@code height}. */
	public static boolean fits(int width, int height) {
		return width >= PANEL_W && height >= PANEL_H;
	}

	/** The panel's top left on a screen of {@code width} by {@code height}: centred, never off the top or left. */
	public static int left(int width) {
		return Math.max(0, (width - PANEL_W) / 2);
	}

	public static int top(int height) {
		return Math.max(0, (height - PANEL_H) / 2);
	}

	/** GUI pixels per block for the Staff, so the tallest Staff fills its room from foot to top. */
	public static float staffScale() {
		return (STAFF_FOOT - STAFF_TOP) * 16.0F / STAFF_MODEL_PIXELS;
	}

	/** The fitting slot's well and the inventory slots' tops left, in menu order (main rows, then the hotbar). */
	public static List<Rect> inventorySlots() {
		List<Rect> slots = new ArrayList<>(36);
		for (int row = 0; row < 3; row++)
			for (int column = 0; column < 9; column++)
				slots.add(new Rect(INVENTORY_LEFT + column * SLOT, INVENTORY_TOP + row * SLOT, 16, 16));
		for (int column = 0; column < 9; column++)
			slots.add(new Rect(INVENTORY_LEFT + column * SLOT, INVENTORY_TOP + HOTBAR_GAP, 16, 16));
		return slots;
	}

	public static Rect fittingSlot() {
		return new Rect(FITTING_X, FITTING_Y, 16, 16);
	}

	// ── The moveset choice ──

	/** How wide a side column's text may run. */
	public static int textWidth(Rect column) {
		return column.w() - TEXT_INSET * 2;
	}

	/** Temper cell {@code index}: the eight Tempers in enum order, then {@link #PLAIN_BLOOD}, three a row, centred. */
	public static Rect temperCell(int index) {
		int row = (TEMPER_COLUMNS - 1) * TEMPER_PITCH_X + CELL;
		int x0 = LEFT.x() + (LEFT.w() - row) / 2;
		return new Rect(x0 + (index % TEMPER_COLUMNS) * TEMPER_PITCH_X, TEMPER_Y + (index / TEMPER_COLUMNS) * TEMPER_PITCH_Y,
				CELL, CELL);
	}

	/** The rows {@code families} heavy families take: one at least (its line when there are none), at most {@link #FAMILY_ROWS}. */
	public static int familyRows(int families) {
		return Math.max(1, Math.min(FAMILY_ROWS, (families + FAMILY_COLUMNS - 1) / FAMILY_COLUMNS));
	}

	/** Heavy family cell {@code index}, four a row along the left column. */
	public static Rect familyCell(int index) {
		return new Rect(LEFT.x() + TEXT_INSET + (index % FAMILY_COLUMNS) * FAMILY_PITCH,
				FAMILY_Y + (index / FAMILY_COLUMNS) * FAMILY_PITCH, CELL, CELL);
	}

	/** The heavy families' area for {@code families} of them, where a Temper with none says so. */
	public static Rect familyArea(int families) {
		return new Rect(LEFT.x() + TEXT_INSET, FAMILY_Y, textWidth(LEFT), familyRows(families) * FAMILY_PITCH - 2);
	}

	/** The variants' header ("Variants"), under {@code families} heavy families' rows. */
	public static int variantHeaderY(int families) {
		return FAMILY_Y + familyRows(families) * FAMILY_PITCH + SECTION_GAP;
	}

	/** The rows {@code variants} variant cells take: none for none, at most {@link #VARIANT_ROWS}. */
	public static int variantRows(int variants) {
		return Math.max(0, Math.min(VARIANT_ROWS, (variants + VARIANT_COLUMNS - 1) / VARIANT_COLUMNS));
	}

	/** Variant cell {@code index}, under the variants' header. */
	public static Rect variantCell(int families, int index) {
		return new Rect(LEFT.x() + TEXT_INSET + (index % VARIANT_COLUMNS) * FAMILY_PITCH,
				variantHeaderY(families) + LINE + 2 + (index / VARIANT_COLUMNS) * FAMILY_PITCH, CELL, CELL);
	}

	/** The status lines' first y, under the variant cells (or straight under the header when there are none). */
	public static int statusY(int families, int variants) {
		return variantHeaderY(families) + LINE + 2 + variantRows(variants) * FAMILY_PITCH;
	}

	/** How many status lines fit under the variants, down to the left column's foot. */
	public static int statusLines(int families, int variants) {
		return Math.max(0, (LEFT.bottom() - 2 - statusY(families, variants)) / LINE_PITCH);
	}

	// ── The map ──

	/** One half of the map's width: a mouse button, or the guard with the sneak key beside it. */
	public static int half() {
		return (RIGHT.w() - MAP_GAP) / 2;
	}

	/** Slot {@code index}'s cell ({@link #LIGHT}, {@link #HEAVY}, {@link #GUARD}, {@link #MOVE}). */
	public static Rect slotCell(int index) {
		int half = half();
		int left = RIGHT.x(), right = RIGHT.right() - half;
		int second = MAP_TOP + TALL_H + MAP_GAP;
		return switch (index) {
			case LIGHT -> new Rect(left, MAP_TOP, half, TALL_H);
			case HEAVY -> new Rect(right, MAP_TOP, half, TALL_H);
			case GUARD -> new Rect(right, second, half, TALL_H);
			default -> new Rect(left, second + TALL_H + MAP_GAP, RIGHT.w(), MOVE_H);
		};
	}

	/** Beside the guard, under the light strike: the sneak key the guard is held with. */
	public static Rect sneakKey() {
		Rect guard = slotCell(GUARD);
		return new Rect(RIGHT.x(), guard.y(), half(), guard.h());
	}

	/** The gap between the two mouse buttons, where the mouse's seam and wheel are drawn. */
	public static Rect mouseSeam() {
		Rect light = slotCell(LIGHT);
		return new Rect(light.right(), MAP_TOP, slotCell(HEAVY).x() - light.right(), TALL_H);
	}

	/** The memory's icon well in a slot's cell: its top right corner. */
	public static Rect cellIcon(Rect cell) {
		return new Rect(cell.right() - CELL - 2, cell.y() + 2, CELL, CELL);
	}

	/** How wide a cell's text lines may run: the whole cell under the icon, or beside it in the movement's cell. */
	public static int cellTextWidth(int index) {
		return index == MOVE ? RIGHT.w() - CELL - 8 : half() - 4;
	}

	/** How wide the title (the slot's name after its input glyph) may run, clear of the icon well. */
	public static int cellTitleWidth(int index) {
		Rect cell = slotCell(index);
		return cellIcon(cell).x() - (cell.x() + CELL_TITLE_X) - 2;
	}

	/** The y of a cell's first text line, from the cell's top. */
	public static int cellTextY(int index) {
		return index == MOVE ? MOVE_TEXT_Y : TALL_TEXT_Y;
	}

	/** How many text lines a cell holds. */
	public static int cellLines(int index) {
		return index == MOVE ? MOVE_LINES : TALL_LINES;
	}

	/** A rectangle in panel pixels. */
	public record Rect(int x, int y, int w, int h) {
		public int right() {
			return x + w;
		}

		public int bottom() {
			return y + h;
		}

		public boolean contains(double px, double py) {
			return px >= x && px < x + w && py >= y && py < y + h;
		}

		public boolean inside(Rect outer) {
			return x >= outer.x && y >= outer.y && right() <= outer.right() && bottom() <= outer.bottom();
		}

		public boolean overlaps(Rect other) {
			return x < other.right() && other.x < right() && y < other.bottom() && other.y < bottom();
		}

		public Rect offset(int dx, int dy) {
			return new Rect(x + dx, y + dy, w, h);
		}
	}
}

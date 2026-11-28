package com.vincenthuto.hemomancy.client.screen.skilltree.util;

import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The rules of a moveset icon's frame (blood moveset, closing pass): which frame an entry wears for its role, and where
 * every piece of it sits at a given icon size. Pure: no drawing, no Minecraft state; {@link MemoryIconFrames} draws what
 * it returns.
 *
 * <p>The frame is laid in a square box: the icon itself (outset 0, where icons stand a pixel apart, as in the Reliquary's
 * drawers) or the ring one pixel outside it (outset 1, the radial and the moveset panel). Manipulation icons are round,
 * so a box's corners are bare and the frame's corner pieces never cover the art.
 * <ul>
 * <li>{@link Kind#FAMILY}, a family: a bone bracket at each corner and, on the side named by
 * {@link #side}, one pale notch per slot the entry fills itself (light on top, heavy on the right, guard at the bottom,
 * movement on the left), so one slot is always in one place. The bottom right corner's point is the Temper pip. A family
 * with forms to choose wears a small iron plate with a bone cross in place of its top right bracket.</li>
 * <li>{@link Kind#KEY_ONLY}, cast only with R: a round rim in bone shade with a blank tab at the bottom, kept from when a key badge
 * sat there; the Temper pip at the rim's top.</li>
 * <li>{@link Kind#SCHOOL}, a school move (or plain blood's base kit): its slot's letter on a small iron plate; in a
 * drawer's moveset row the letter stands beside the socket instead.</li>
 * <li>{@link Kind#TOOL}, a known tool: the one-pixel bone frame it already had, outside the icon.</li>
 * </ul>
 */
public final class MemoryFrameLayout {
	private MemoryFrameLayout() {
	}

	/** The frame an icon wears. */
	public enum Kind {
		FAMILY, KEY_ONLY, SCHOOL, TOOL, NONE
	}

	/** The side of the box a slot's notch sits on. */
	public enum Side {
		TOP, RIGHT, BOTTOM, LEFT
	}

	/** What a piece is drawn in: the living HUD's bone and iron, and the entry's Temper. */
	public enum Tone {
		BONE, BONE_PALE, BONE_SHADE, IRON, TEMPER
	}

	public record Rect(int x, int y, int w, int h) {
		public int right() {
			return x + w;
		}

		public int bottom() {
			return y + h;
		}

		public boolean overlaps(Rect other) {
			return x < other.right() && other.x < right() && y < other.bottom() && other.y < bottom();
		}
	}

	public record Piece(Rect rect, Tone tone) {
	}

	/**
	 * The sizes of a frame in a box {@code box} pixels wide: the bracket's arm, the notch's length, the key tab's width and
	 * height, the forms plate's side. Lines are one pixel at every size the moveset draws (8 to 18).
	 */
	public record Geometry(int box, int arm, int notch, int tabW, int tabH, int plate) {
		/** The first pixel of a notch along its side. */
		public int notchStart() {
			return (box - notch) / 2;
		}
	}

	/** The frame for an entry's role: a heavy family, a memory R casts, a school or base move's slot letter, a tool. */
	public static Kind kind(Optional<ReliquaryPool.Role> role) {
		if (role.isEmpty()) return Kind.NONE;
		return switch (role.get()) {
			case FAMILY -> Kind.FAMILY;
			case CASTS -> Kind.KEY_ONLY;
			case SCHOOL -> Kind.SCHOOL;
			case TOOL -> Kind.TOOL;
		};
	}

	/** The side a slot's notch sits on: light on top, heavy on the right, guard at the bottom, movement on the left. */
	public static Side side(MovesetSlot slot) {
		return switch (slot) {
			case LIGHT -> Side.TOP;
			case HEAVY -> Side.RIGHT;
			case GUARD -> Side.BOTTOM;
			case MOVE -> Side.LEFT;
		};
	}

	public static Geometry geometry(int box) {
		int arm = Math.max(2, box / 4);
		int notch = Math.max(2, box / 4);
		int tabW = Math.max(3, box / 3);
		int tabH = box >= 14 ? 3 : 2;
		int plate = box >= 14 ? 5 : 3;
		return new Geometry(box, arm, notch, tabW, tabH, plate);
	}

	/** The box a frame is laid in: the icon, or the ring {@code outset} pixels outside it. */
	public static Rect box(int iconX, int iconY, int iconSize, int outset) {
		return new Rect(iconX - outset, iconY - outset, iconSize + outset * 2, iconSize + outset * 2);
	}

	/** Every piece of {@code kind}'s frame in {@code box}, back to front. A school move's letter is drawn by the caller. */
	public static List<Piece> pieces(Kind kind, Set<MovesetSlot> filled, boolean forms, Rect box) {
		return switch (kind) {
			case FAMILY -> family(filled, forms, box);
			case KEY_ONLY -> keyOnly(box);
			case TOOL -> tool(box);
			case SCHOOL, NONE -> List.of();
		};
	}

	private static List<Piece> family(Set<MovesetSlot> filled, boolean forms, Rect box) {
		Geometry g = geometry(box.w());
		List<Piece> pieces = new ArrayList<>();
		int x = box.x(), y = box.y(), s = box.w(), a = g.arm();
		// Top left, top right, bottom left, bottom right: an arm along the edge and one down (or up) the side.
		addCorner(pieces, x, y, a, false, false);
		if (!forms) addCorner(pieces, x + s - a, y, a, true, false);
		addCorner(pieces, x, y + s - a, a, false, true);
		addCorner(pieces, x + s - a, y + s - a, a, true, true);
		for (MovesetSlot slot : MovesetSlot.values()) {
			if (filled.contains(slot)) pieces.add(new Piece(notch(box, slot), Tone.BONE_PALE));
		}
		pieces.add(new Piece(new Rect(x + s - 1, y + s - 1, 1, 1), Tone.TEMPER));
		if (forms) pieces.addAll(formsMark(box));
		return pieces;
	}

	/** One corner of the bracket, {@code arm} pixels each way from the box corner. */
	private static void addCorner(List<Piece> pieces, int cx, int cy, int arm, boolean right, boolean bottom) {
		int edgeY = bottom ? cy + arm - 1 : cy;
		int sideX = right ? cx + arm - 1 : cx;
		pieces.add(new Piece(new Rect(cx, edgeY, arm, 1), Tone.BONE));
		pieces.add(new Piece(new Rect(sideX, cy, 1, arm), Tone.BONE));
	}

	/** The notch for {@code slot}: centred on its side, on the box's edge line. */
	public static Rect notch(Rect box, MovesetSlot slot) {
		Geometry g = geometry(box.w());
		int s = box.w(), n = g.notch(), at = g.notchStart();
		return switch (side(slot)) {
			case TOP -> new Rect(box.x() + at, box.y(), n, 1);
			case BOTTOM -> new Rect(box.x() + at, box.bottom() - 1, n, 1);
			case LEFT -> new Rect(box.x(), box.y() + at, 1, n);
			case RIGHT -> new Rect(box.right() - 1, box.y() + at, 1, n);
		};
	}

	/**
	 * A family with forms to choose: an iron plate with a bone cross in the box's top right corner, where its top right
	 * bracket would be; inside the box, so it never reaches a neighbour a pixel away.
	 */
	public static List<Piece> formsMark(Rect box) {
		int p = geometry(box.w()).plate();
		int px = box.right() - p, py = box.y();
		int mid = p / 2;
		return List.of(new Piece(new Rect(px, py, p, p), Tone.IRON),
				new Piece(new Rect(px, py + mid, p, 1), Tone.BONE_PALE),
				new Piece(new Rect(px + mid, py, 1, p), Tone.BONE_PALE));
	}

	private static List<Piece> keyOnly(Rect box) {
		List<Piece> pieces = new ArrayList<>();
		for (Rect run : rim(box)) pieces.add(new Piece(run, Tone.BONE_SHADE));
		pieces.add(new Piece(keyTab(box), Tone.BONE));
		int pipW = box.w() % 2 == 0 ? 2 : 1;
		pieces.add(new Piece(new Rect(box.x() + (box.w() - pipW) / 2, box.y(), pipW, 1), Tone.TEMPER));
		return pieces;
	}

	/**
	 * The round rim: every pixel of the box inside its inscribed circle with a neighbour outside it, as runs along each
	 * row.
	 */
	public static List<Rect> rim(Rect box) {
		int s = box.w();
		List<Rect> runs = new ArrayList<>();
		for (int row = 0; row < s; row++) {
			int start = -1;
			for (int col = 0; col <= s; col++) {
				boolean on = col < s && inside(col, row, s) && (!inside(col - 1, row, s) || !inside(col + 1, row, s)
						|| !inside(col, row - 1, s) || !inside(col, row + 1, s));
				if (on && start < 0) start = col;
				if (!on && start >= 0) {
					runs.add(new Rect(box.x() + start, box.y() + row, col - start, 1));
					start = -1;
				}
			}
		}
		return runs;
	}

	private static boolean inside(int col, int row, int s) {
		if (col < 0 || row < 0 || col >= s || row >= s) return false;
		double r = s / 2.0;
		double dx = col + 0.5 - r, dy = row + 0.5 - r;
		return dx * dx + dy * dy <= r * r;
	}

	/** The key tab: centred under the rim, its last row one pixel below the box. */
	public static Rect keyTab(Rect box) {
		Geometry g = geometry(box.w());
		int w = g.tabW() + ((box.w() - g.tabW()) % 2);
		return new Rect(box.x() + (box.w() - w) / 2, box.bottom() - g.tabH() + 1, w, g.tabH());
	}

	private static List<Piece> tool(Rect box) {
		int x = box.x() - 1, y = box.y() - 1, s = box.w() + 2;
		return List.of(new Piece(new Rect(x, y, s, 1), Tone.BONE_SHADE), new Piece(new Rect(x, y + s - 1, s, 1), Tone.BONE_SHADE),
				new Piece(new Rect(x, y, 1, s), Tone.BONE_SHADE), new Piece(new Rect(x + s - 1, y, 1, s), Tone.BONE_SHADE));
	}

	// ── Letters ──

	/**
	 * Screen pixels per font pixel for a slot letter beside a socket {@code socket} GUI pixels tall at {@code guiScale}: a
	 * whole number, the letter's seven rows about three quarters of the socket, never under one.
	 */
	public static int letterPixels(int socket, int guiScale) {
		return Math.max(1, Math.round(socket * Math.max(1, guiScale) * 0.75F / 7.0F));
	}

	/** The GUI pixels a slot letter takes beside its socket: five font pixels of letter and one of space, rounded up. */
	public static int letterRoom(int socket, int guiScale) {
		int gui = Math.max(1, guiScale);
		return (6 * letterPixels(socket, guiScale) + gui - 1) / gui;
	}

	/**
	 * Where a drawer's moveset row puts socket {@code index}: its letter, then the socket, then {@code gap} pixels, from
	 * {@code left}.
	 */
	public static int rowSocketX(int left, int index, int socket, int gap, int guiScale) {
		int room = letterRoom(socket, guiScale);
		return left + room + index * (room + socket + gap);
	}

	/** The crest a family may draw in place of its icon, if the texture exists: {@code textures/gui/moveset_crest/<id>.png}. */
	public static String crestPath(String id) {
		return "textures/gui/moveset_crest/" + id + ".png";
	}
}

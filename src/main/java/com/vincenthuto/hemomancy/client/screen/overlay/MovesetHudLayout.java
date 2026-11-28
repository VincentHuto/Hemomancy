package com.vincenthuto.hemomancy.client.screen.overlay;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the moveset panel's parts sit, in whole GUI pixels: the four slot cells (the Staff's moveset, as the Staff
 * Cradle set it) over one cell for the radial's selected memory, the one R casts, with a well for its name beside it
 * (the owner's correction, 2026-11-27: no pins), and at the end of that row one cell for the Cradle Temper's weapon form,
 * the one G flicks (weapon forms in the moveset, 2026-11-28), under the movement slot, all seated in the blood HUD's
 * living binding; the two verb cells that
 * stand in for the slot row in the open grip; and under the binding two labels, the moveset's name and the grip, as the
 * vessel's degree and volume sit under it. The panel hangs on the blood HUD's inward side, level with its top in a top corner and with its bottom in a
 * bottom one; with no blood HUD it takes the corner itself. Where it would reach over the hotbar's health and armour
 * rows it rises clear of them, as the blood HUD does. {@code seats} is the block of cells the binding is grown round;
 * {@code frame} adds the binding's room and the labels. Pure: no client class, so it is tested on the JVM.
 */
public record MovesetHudLayout(Box frame, Box seats, Box name, Box grip, List<Box> slots, List<Box> verbs, Box reasons,
		Box selected, Box selectedName, Box form) {
	/** One slot well: a 16-pixel icon with a pixel of frame round it. */
	public static final int CELL = 18;
	/** The binding's lattice between two wells. */
	public static final int GAP = 2;
	/**
	 * Room round the seats for the binding, in GUI pixels: its art reaches {@link BloodHudLayout#MARGIN} art pixels out,
	 * which is 4 GUI pixels at GUI scales 2 and 4 and 5 1/3 at 3, drawn at the blood HUD's own art scale.
	 */
	public static final int BINDING = 6;
	/** One label line: text a little under three quarters scale. */
	public static final int LINE = 7;
	public static final int LABELS = LINE * 2 + 1;
	/**
	 * The row under the slots where a school move that cannot answer now says why (the owner's decision, 2026-11-27), inside
	 * the seats so the binding rings it. Room for two lines of the smallest whole-pixel text inside the well's rim (BM-154,
	 * 2026-11-28): when the reasons do not fit side by side they stack, so every reason that shows is read in full.
	 */
	public static final int REASON = 12;
	/** The most lines the reasons' row splits into. */
	public static final int REASON_LINES = 2;
	/** Space between the blood HUD's box and the frame. */
	public static final int BESIDE = 2;
	public static final int ROW = CELL * 4 + GAP * 3;
	public static final int SEATS_H = CELL * 2 + GAP * 2 + REASON;
	public static final int FRAME_W = ROW + BINDING * 2;
	public static final int FRAME_H = SEATS_H + BINDING * 2 + LABELS;
	/** Screen edges kept clear, as {@link BloodHudLayout#place} keeps them. */
	static final int EDGE = 4;
	static final int BOTTOM_INSET = 30;
	static final int HOTBAR_INSET = 52;
	static final int HOTBAR_HALF_WIDTH = 91;
	static final int STATUS_ICONS_INSET = 30;

	/** A box in GUI pixels. */
	public record Box(int x, int y, int w, int h) {
		public int right() {
			return x + w;
		}

		public int bottom() {
			return y + h;
		}

		public boolean overlaps(Box other) {
			return other != null && x < other.right() && other.x < right() && y < other.bottom() && other.y < bottom();
		}

		public boolean contains(Box other) {
			return other.x >= x && other.y >= y && other.right() <= right() && other.bottom() <= bottom();
		}
	}

	/** Every cell drawn in the weapon grip, plus the two labels and the reasons' row. */
	public List<Box> parts() {
		List<Box> out = new ArrayList<>();
		out.add(name);
		out.add(grip);
		out.addAll(slots);
		out.add(reasons);
		out.add(selected);
		out.add(selectedName);
		out.add(form);
		return out;
	}

	/**
	 * Places the panel on a {@code screenWidth} by {@code screenHeight} GUI screen beside {@code bloodHud}, the blood
	 * HUD's screen box (null when it is not shown), in the corner the blood HUD is set to.
	 */
	public static MovesetHudLayout place(int screenWidth, int screenHeight, Box bloodHud, boolean left, boolean top) {
		int x, y;
		if (bloodHud == null) {
			x = left ? EDGE : screenWidth - EDGE - FRAME_W;
			y = top ? (left ? EDGE : STATUS_ICONS_INSET) : screenHeight - BOTTOM_INSET - FRAME_H;
		} else {
			x = left ? bloodHud.right() + BESIDE : bloodHud.x() - BESIDE - FRAME_W;
			y = top ? bloodHud.y() : bloodHud.bottom() - FRAME_H;
			if (x < EDGE || x + FRAME_W > screenWidth - EDGE) {
				// No room beside it: stacked under it in a top corner, over it in a bottom one.
				x = left ? bloodHud.x() : bloodHud.right() - FRAME_W;
				y = top ? bloodHud.bottom() + BESIDE : bloodHud.y() - BESIDE - FRAME_H;
			}
		}
		x = Math.max(EDGE, Math.min(x, screenWidth - EDGE - FRAME_W));
		if (!top && x < screenWidth / 2 + HOTBAR_HALF_WIDTH && x + FRAME_W > screenWidth / 2 - HOTBAR_HALF_WIDTH) {
			y = Math.min(y, screenHeight - HOTBAR_INSET - FRAME_H);
		}
		y = Math.max(EDGE, Math.min(y, screenHeight - EDGE - FRAME_H));
		return at(x, y);
	}

	/** The panel with its frame's top-left corner at ({@code x}, {@code y}). */
	public static MovesetHudLayout at(int x, int y) {
		int sx = x + BINDING, sy = y + BINDING;
		int row0 = sy, reasonY = row0 + CELL + GAP, row1 = reasonY + REASON + GAP;
		List<Box> slots = new ArrayList<>(4), verbs = new ArrayList<>(2);
		for (int i = 0; i < 4; i++) slots.add(new Box(sx + i * (CELL + GAP), row0, CELL, CELL));
		for (int i = 0; i < 2; i++) verbs.add(new Box(sx + i * 2 * (CELL + GAP), row0, CELL * 2 + GAP, CELL));
		int labels = sy + SEATS_H + BINDING;
		// The bottom row: what R casts under the light slot, its name's well under the heavy and guard slots, and the form
		// G flicks under the movement slot, so the reasons' row between them speaks for both.
		Box form = new Box(slots.get(3).x(), row1, CELL, CELL);
		return new MovesetHudLayout(new Box(x, y, FRAME_W, FRAME_H), new Box(sx, sy, ROW, SEATS_H),
				new Box(sx, labels, ROW, LINE), new Box(sx, labels + LINE + 1, ROW, LINE),
				List.copyOf(slots), List.copyOf(verbs), new Box(sx, reasonY, ROW, REASON), new Box(sx, row1, CELL, CELL),
				new Box(sx + CELL + GAP, row1, form.x() - GAP - (sx + CELL + GAP), CELL), form);
	}

	/**
	 * One reason's label in the reasons' row: its box, the run of slots it speaks for, the reason, and the line of the row
	 * it sits on (0 on a row of one line).
	 */
	public record ReasonLabel(Box box, int first, int last, String reason, int line) {
	}

	/**
	 * How the reasons' row is drawn: its labels (each reason the one chosen, full or short), the text scale in GUI pixels
	 * per font pixel, the lines it uses, and whether every label has the room its text wants ({@code false} only on the
	 * last-resort row, whose text the drawing shrinks and cuts).
	 */
	public record ReasonPlan(List<ReasonLabel> labels, float scale, int lines, boolean fits) {
	}

	/** The height of one line of the reasons' row split into {@code lines}, inside the well's one-pixel rim. */
	public static int reasonLineHeight(int lines) {
		return lines <= 1 ? REASON : (REASON - 2) / lines;
	}

	/**
	 * How to draw the reasons so each is read in full (BM-154, 2026-11-28). {@code full} holds one lang key per slot (null
	 * where the slot answers) and {@code shortened} the same with a shorter line where one exists; {@code fontWidth} is a
	 * key's width in font pixels and {@code lineHeight} a font line's. Tried in order: the full lines, then the short ones;
	 * for each, the text scale from {@code preferredScale} down a screen pixel at a time to one screen pixel per font pixel
	 * at GUI scale {@code gui}; at each scale one line, then the row split into lines a label each the text fits in. The
	 * first arrangement in which every label has its text's width wins. With none, the short lines on one line at the
	 * smallest scale, shrunk and cut as before.
	 */
	public ReasonPlan planReasons(List<String> full, List<String> shortened, java.util.function.ToIntFunction<String> fontWidth,
			int lineHeight, float preferredScale, int gui) {
		float smallest = 1.0F / gui;
		for (List<String> keys : List.of(full, shortened)) {
			for (int pixels = Math.max(1, Math.round(preferredScale * gui)); pixels >= 1; pixels--) {
				float scale = pixels / (float) gui;
				List<Integer> widths = widths(keys, fontWidth, scale);
				for (int lines = 1; lines <= REASON_LINES; lines++) {
					if (lineHeight * scale > reasonLineHeight(lines)) continue;
					List<ReasonLabel> labels = arrangeReasons(keys, widths, lines);
					if (labels != null) return new ReasonPlan(labels, scale, lines, true);
				}
			}
		}
		return new ReasonPlan(reasonLabels(shortened, widths(shortened, fontWidth, smallest)), smallest, 1, false);
	}

	private static List<Integer> widths(List<String> keys, java.util.function.ToIntFunction<String> fontWidth, float scale) {
		List<Integer> out = new ArrayList<>(keys.size());
		for (String key : keys) out.add(key == null ? 0 : (int) Math.ceil(fontWidth.applyAsInt(key) * scale - 1.0E-4F));
		return out;
	}

	/**
	 * The reasons laid out on {@code lines} lines of the row so that every label is at least the width it would like
	 * ({@code widths}, in GUI pixels, plus a pixel each side), covers its own slots and overlaps no label on its line; or
	 * null when no such arrangement exists. Neighbouring slots with the same reason share one label. Every way of sharing
	 * the labels out over the lines is tried, the earlier slots' labels kept on the upper lines first, and the first that
	 * fits is kept; on each line the labels sit as
	 * near centred under their slots as their neighbours let them.
	 */
	public List<ReasonLabel> arrangeReasons(List<String> perSlot, List<Integer> widths, int lines) {
		List<int[]> runs = runs(perSlot);
		int n = runs.size();
		if (n == 0) return List.of();
		int[] w = new int[n];
		for (int r = 0; r < n; r++) {
			int first = runs.get(r)[0], last = runs.get(r)[1], wanted = 0;
			for (int i = first; i <= last; i++) wanted = Math.max(wanted, i < widths.size() ? widths.get(i) : 0);
			w[r] = Math.max(slots.get(last).right() - slots.get(first).x(), wanted + 2);
		}
		int ways = 1;
		for (int r = 0; r < n; r++) ways *= lines;
		int lineH = reasonLineHeight(lines);
		for (int way = 0; way < ways; way++) {
			int[] lineOf = new int[n];
			// The first label is the most significant digit, so the earlier slots keep the top line where they can.
			for (int r = n - 1, rest = way; r >= 0; r--, rest /= lines) lineOf[r] = rest % lines;
			if (lines > 1 && !usesEveryLine(lineOf, lines)) continue;
			int[] x = new int[n];
			boolean fits = true;
			for (int line = 0; line < lines && fits; line++) fits = placeLine(runs, w, lineOf, line, x);
			if (!fits) continue;
			List<ReasonLabel> out = new ArrayList<>(n);
			for (int r = 0; r < n; r++) {
				int y = lines <= 1 ? reasons.y() : reasons.y() + 1 + lineOf[r] * lineH;
				out.add(new ReasonLabel(new Box(x[r], y, w[r], lineH), runs.get(r)[0], runs.get(r)[1],
						perSlot.get(runs.get(r)[0]), lineOf[r]));
			}
			return out;
		}
		return null;
	}

	private static boolean usesEveryLine(int[] lineOf, int lines) {
		boolean[] used = new boolean[lines];
		for (int line : lineOf) used[line] = true;
		for (boolean u : used) if (!u) return false;
		return true;
	}

	/**
	 * Places the labels on {@code line}, in slot order, into {@code x}: each between the end of the label before and the
	 * room the labels after it need, covering its own slots, as near centred under them as that allows. False when they
	 * cannot all fit.
	 */
	private boolean placeLine(List<int[]> runs, int[] w, int[] lineOf, int line, int[] x) {
		List<Integer> on = new ArrayList<>();
		for (int r = 0; r < runs.size(); r++) if (lineOf[r] == line) on.add(r);
		int m = on.size();
		int[] lo = new int[m], hi = new int[m];
		for (int k = 0; k < m; k++) {
			int r = on.get(k);
			int left = slots.get(runs.get(r)[0]).x(), right = slots.get(runs.get(r)[1]).right();
			lo[k] = Math.max(reasons.x(), right - w[r]);
			hi[k] = Math.min(reasons.right() - w[r], left);
		}
		// The latest each may start so the labels after it still fit, then the earliest after the one before.
		for (int k = m - 2; k >= 0; k--) hi[k] = Math.min(hi[k], hi[k + 1] - w[on.get(k)]);
		int end = reasons.x();
		for (int k = 0; k < m; k++) {
			int r = on.get(k);
			int left = slots.get(runs.get(r)[0]).x(), right = slots.get(runs.get(r)[1]).right();
			int min = Math.max(lo[k], end);
			if (min > hi[k]) return false;
			x[r] = Math.max(min, Math.min((left + right - w[r]) / 2, hi[k]));
			end = x[r] + w[r];
		}
		return true;
	}

	private List<int[]> runs(List<String> perSlot) {
		List<int[]> runs = new ArrayList<>();
		for (int i = 0; i < slots.size() && i < perSlot.size(); i++) {
			String reason = perSlot.get(i);
			if (reason == null) continue;
			int[] last = runs.isEmpty() ? null : runs.get(runs.size() - 1);
			if (last != null && last[1] == i - 1 && reason.equals(perSlot.get(last[0]))) last[1] = i;
			else runs.add(new int[] {i, i});
		}
		return runs;
	}

	/**
	 * The last-resort row, on one line (see {@link #planReasons}): {@code perSlot} holds one entry per slot (null where
	 * the slot answers), and {@code widths} the width each slot's reason would like, in GUI pixels. Neighbouring slots with
	 * the same reason share one label over both. Each label is centred under its slots at the width it would like, then
	 * kept inside its share of the row: from halfway between it and the label before to halfway between it and the label
	 * after (the row's ends at the edges). It never narrows below its own slots. The labels never overlap; text that still
	 * does not fit is shrunk and cut by the drawing.
	 */
	public List<ReasonLabel> reasonLabels(List<String> perSlot, List<Integer> widths) {
		List<int[]> runs = runs(perSlot);
		List<ReasonLabel> out = new ArrayList<>(runs.size());
		for (int r = 0; r < runs.size(); r++) {
			int first = runs.get(r)[0], last = runs.get(r)[1];
			int left = slots.get(first).x(), right = slots.get(last).right();
			int lo = r == 0 ? reasons.x() : (slots.get(runs.get(r - 1)[1]).right() + left + 1) / 2;
			int hi = r == runs.size() - 1 ? reasons.right() : (right + slots.get(runs.get(r + 1)[0]).x()) / 2;
			int wanted = 0;
			for (int i = first; i <= last; i++) wanted = Math.max(wanted, i < widths.size() ? widths.get(i) : 0);
			int w = Math.max(right - left, Math.min(wanted + 2, hi - lo));
			int x = (left + right - w) / 2;
			x = Math.max(lo, Math.min(x, hi - w));
			out.add(new ReasonLabel(new Box(x, reasons.y(), w, reasons.h()), first, last, perSlot.get(first), 0));
		}
		return out;
	}
}

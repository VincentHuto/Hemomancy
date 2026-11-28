package com.vincenthuto.hemomancy.client.screen.overlay;

import com.vincenthuto.hemomancy.client.screen.overlay.BloodHudLayout.Reserve;
import com.vincenthuto.hemomancy.client.screen.overlay.MovesetHudLayout.Box;
import com.vincenthuto.hemomancy.support.ResourceReader;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MovesetHudLayoutTest {
	/** The review window and a small one, in screen pixels. */
	private static final int[][] WINDOWS = {{1280, 720}, {854, 480}};
	private static final int[] GUI_SCALES = {2, 3, 4};

	/** The blood HUD's screen box for {@code layout} placed as the overlay places it, or null when nothing shows. */
	private static Box bloodHud(BloodHudLayout layout, int width, int height, boolean left, boolean top, int scale) {
		if (layout == null || layout.empty()) return null;
		BloodHudLayout.Placement placement = layout.place(width, height, left, top, false, scale);
		int x = (int) Math.floor(placement.x()), y = (int) Math.floor(placement.y());
		int right = (int) Math.ceil(placement.screenX(layout.width()));
		int bottom = (int) Math.ceil(placement.screenY(layout.height()));
		return new Box(x, y, right - x, bottom - y);
	}

	private static List<BloodHudLayout> hudStates(boolean mirrored) {
		List<BloodHudLayout> out = new ArrayList<>();
		out.add(null);
		out.add(new BloodHudLayout(true, Reserve.NONE, false, false, mirrored));
		out.add(new BloodHudLayout(true, Reserve.NONE, true, true, mirrored));
		for (Reserve reserve : new Reserve[]{Reserve.GOURD, Reserve.HORN, Reserve.RIB})
			out.add(new BloodHudLayout(true, reserve, true, true, mirrored));
		out.add(new BloodHudLayout(false, Reserve.NONE, true, false, mirrored));
		return out;
	}

	@Test
	void noCellOverlapsAnotherOrTheVesselAtGuiScalesTwoToFour() {
		for (int[] window : WINDOWS) for (int scale : GUI_SCALES) {
			int width = (int) Math.ceil(window[0] / (double) scale), height = (int) Math.ceil(window[1] / (double) scale);
			for (int corner = 0; corner < 4; corner++) {
				boolean left = corner == 0 || corner == 2, top = corner < 2;
				for (BloodHudLayout hud : hudStates(!left)) {
					Box vessel = bloodHud(hud, width, height, left, top, scale);
					MovesetHudLayout layout = MovesetHudLayout.place(width, height, vessel, left, top);
					String where = window[0] + "x" + window[1] + " gui " + scale + " corner " + corner + " "
							+ (hud == null ? "no HUD" : hud.key());
					assertFalse(layout.frame().overlaps(vessel), "the panel covers the blood HUD: " + where);
					assertTrue(new Box(0, 0, width, height).contains(layout.frame()), "the panel leaves the screen: " + where);
					assertTrue(layout.frame().contains(layout.seats()), where);
					for (Box cell : layout.slots()) assertTrue(layout.seats().contains(cell), "a slot sits off its seat: " + where);
					assertTrue(layout.seats().contains(layout.selected()), "the selected memory's cell sits off its seat: " + where);
					assertTrue(layout.seats().contains(layout.selectedName()), "the selected memory's name sits off its seat: " + where);
					assertTrue(layout.seats().contains(layout.form()), "the form's cell sits off its seat: " + where);
					assertFalse(layout.name().overlaps(layout.seats()) || layout.grip().overlaps(layout.seats()),
							"a label covers the binding's seats: " + where);
					List<Box> parts = layout.parts();
					for (int i = 0; i < parts.size(); i++) {
						assertTrue(layout.frame().contains(parts.get(i)), "a part sits outside the panel: " + where);
						for (int j = i + 1; j < parts.size(); j++)
							assertFalse(parts.get(i).overlaps(parts.get(j)), "two cells overlap: " + where + " " + i + "/" + j);
					}
					for (Box verb : layout.verbs()) {
						assertTrue(layout.seats().contains(verb), where);
						assertFalse(verb.overlaps(layout.selected()) || verb.overlaps(layout.selectedName()),
								"a verb cell covers the selected memory: " + where);
						assertFalse(verb.overlaps(layout.form()), "a verb cell covers the form's cell: " + where);
						assertFalse(verb.overlaps(layout.name()) || verb.overlaps(layout.grip()), where);
					}
					assertFalse(layout.verbs().get(0).overlaps(layout.verbs().get(1)), where);
				}
			}
		}
	}

	@Test
	void noLargerThanTheFirstPanel() {
		// The first panel's frame was 95 by 74 GUI pixels; the rework must not grow past it, but for the reasons' row's
		// second line (BM-154, 2026-11-28): two reasons side by side could not both be read in full in one 7-pixel line,
		// so the row is 12 pixels, two lines of the smallest whole-pixel text, and the frame 79 high.
		assertTrue(MovesetHudLayout.FRAME_W <= 95 && MovesetHudLayout.FRAME_H <= 79);
	}

	/** One cell for what R casts, under the first slot, and its name's well running to the form's cell (no pins). */
	@Test
	void theSelectedMemoryHasOneCellAndItsNameUnderTheSlots() {
		MovesetHudLayout layout = MovesetHudLayout.at(10, 10);
		Box first = layout.slots().get(0), guard = layout.slots().get(2);
		assertTrue(layout.selected().x() == first.x() && layout.selected().w() == MovesetHudLayout.CELL
				&& layout.selected().y() == layout.reasons().bottom() + MovesetHudLayout.GAP);
		assertTrue(layout.selectedName().x() == layout.selected().right() + MovesetHudLayout.GAP
				&& layout.selectedName().right() == guard.right() && layout.selectedName().y() == layout.selected().y());
	}

	/**
	 * The form G flicks (weapon forms in the moveset, 2026-11-28): one cell at the end of the bottom row, straight under
	 * the movement slot, so the reasons' row between them can carry its reason; the name's well stops a gap short of it.
	 */
	@Test
	void theFormsCellSitsUnderTheMovementSlot() {
		MovesetHudLayout layout = MovesetHudLayout.at(10, 10);
		Box move = layout.slots().get(3), form = layout.form();
		assertTrue(form.x() == move.x() && form.w() == MovesetHudLayout.CELL && form.h() == MovesetHudLayout.CELL,
				"the form's cell is not under the movement slot: " + form);
		assertTrue(form.y() == layout.selected().y() && form.y() == layout.reasons().bottom() + MovesetHudLayout.GAP);
		assertTrue(layout.selectedName().right() + MovesetHudLayout.GAP == form.x(), "the name's well runs into the form");
		assertFalse(form.overlaps(layout.selectedName()) || form.overlaps(layout.selected()));
	}

	@Test
	void theVerbCellsStandWhereTheSlotRowWas() {
		MovesetHudLayout layout = MovesetHudLayout.at(10, 10);
		assertTrue(layout.verbs().get(0).x() == layout.slots().get(0).x()
				&& layout.verbs().get(1).right() == layout.slots().get(3).right()
				&& layout.verbs().get(0).y() == layout.slots().get(0).y());
	}

	/** The reasons' row runs the slot row's width between the slots and the selected memory, inside the seats. */
	@Test
	void theReasonsRowSitsUnderTheSlots() {
		MovesetHudLayout layout = MovesetHudLayout.at(10, 10);
		Box reasons = layout.reasons(), first = layout.slots().get(0), last = layout.slots().get(3);
		assertTrue(reasons.x() == first.x() && reasons.right() == last.right(), "the row does not span the slots");
		assertTrue(reasons.y() == first.bottom() + MovesetHudLayout.GAP && reasons.h() == MovesetHudLayout.REASON);
		assertTrue(layout.seats().contains(reasons), "the reasons' row sits off the seats");
	}

	/**
	 * Every mix of reasons over the four slots, at short and long widths: a label covers its slots and stays in the
	 * reasons' row, neighbours with the same reason share one label, and no two labels overlap.
	 */
	@Test
	void reasonLabelsCoverTheirSlotsAndNeverOverlap() {
		MovesetHudLayout layout = MovesetHudLayout.at(10, 10);
		String[] choices = {null, "a", "b"};
		for (int widthCase : new int[] {4, 18, 30, 60, 200}) {
			for (int mask = 0; mask < 81; mask++) {
				List<String> reasons = new ArrayList<>();
				List<Integer> widths = new ArrayList<>();
				for (int i = 0, m = mask; i < 4; i++, m /= 3) {
					reasons.add(choices[m % 3]);
					widths.add(choices[m % 3] == null ? 0 : widthCase);
				}
				List<MovesetHudLayout.ReasonLabel> labels = layout.reasonLabels(reasons, widths);
				int covered = 0;
				for (int i = 0; i < labels.size(); i++) {
					MovesetHudLayout.ReasonLabel label = labels.get(i);
					String where = reasons + " at " + widthCase + ": " + label;
					assertTrue(layout.reasons().contains(label.box()), "a label leaves the reasons' row: " + where);
					assertTrue(label.box().x() <= layout.slots().get(label.first()).x()
							&& label.box().right() >= layout.slots().get(label.last()).right(), "a label is narrower than its slots: " + where);
					for (int slot = label.first(); slot <= label.last(); slot++) {
						assertTrue(label.reason().equals(reasons.get(slot)), "a label speaks for a slot with another reason: " + where);
						covered++;
					}
					if (label.first() > 0) assertFalse(label.reason().equals(reasons.get(label.first() - 1)), "a run was split: " + where);
					for (int j = i + 1; j < labels.size(); j++)
						assertFalse(label.box().overlaps(labels.get(j).box()), "two labels overlap: " + where);
				}
				assertTrue(covered == reasons.stream().filter(java.util.Objects::nonNull).count(), "a reason has no label: " + reasons);
			}
		}
	}

	/** A short reason under one slot sits centred under it when its neighbours have none. */
	@Test
	void aLoneReasonIsCentredUnderItsSlot() {
		MovesetHudLayout layout = MovesetHudLayout.at(10, 10);
		List<MovesetHudLayout.ReasonLabel> labels = layout.reasonLabels(java.util.Arrays.asList(null, "a", null, null),
				List.of(0, 30, 0, 0));
		Box slot = layout.slots().get(1), box = labels.get(0).box();
		assertTrue(labels.size() == 1 && Math.abs((box.x() + box.right()) - (slot.x() + slot.right())) <= 1, "not centred: " + box);
	}

	// ── Every reason read in full (BM-154, 2026-11-28) ──

	private static final String REASON = "hud.hemomancy.moveset.reason.";
	private static final String FINISHER = "hud.hemomancy.moveset.finisher.";
	/** The overlay's label scale and the vanilla font's line height. */
	private static final float TEXT_SCALE = 0.65F;
	private static final int LINE_HEIGHT = 9;
	/** The vanilla ASCII sheet's advances in font pixels, where they are not the usual six. */
	private static final Map<Character, Integer> NARROW = Map.ofEntries(Map.entry(' ', 4), Map.entry('!', 2),
			Map.entry('"', 4), Map.entry('\'', 2), Map.entry('(', 4), Map.entry(')', 4), Map.entry('*', 4),
			Map.entry(',', 2), Map.entry('.', 2), Map.entry(':', 2), Map.entry(';', 2), Map.entry('<', 5),
			Map.entry('>', 5), Map.entry('@', 7), Map.entry('I', 4), Map.entry('[', 4), Map.entry(']', 4),
			Map.entry('`', 3), Map.entry('f', 5), Map.entry('i', 2), Map.entry('k', 5), Map.entry('l', 3),
			Map.entry('t', 4), Map.entry('{', 4), Map.entry('|', 2), Map.entry('}', 4), Map.entry('~', 7));

	private static Map<String, String> english() {
		Map<String, String> out = new java.util.HashMap<>();
		ResourceReader.asset("lang/en_us.json").entrySet().forEach(e -> out.put(e.getKey(), e.getValue().getAsString()));
		return out;
	}

	private static int fontWidth(Map<String, String> english, String key) {
		String text = english.get(key);
		assertTrue(text != null, "en_us.json has no " + key);
		int w = 0;
		for (char c : text.toCharArray()) w += NARROW.getOrDefault(c, 6);
		return w;
	}

	/** The key the overlay falls back to: its {@code .short} line where one exists. */
	private static String shortened(Map<String, String> english, String key) {
		return key != null && english.containsKey(key + ".short") ? key + ".short" : key;
	}

	private static List<String> keys(Map<String, String> english, String prefix, boolean flick) {
		return english.keySet().stream()
				.filter(k -> k.startsWith(prefix) && !k.endsWith(".short"))
				.filter(k -> !prefix.equals(REASON) || k.substring(REASON.length()).startsWith("flick_") == flick)
				.sorted().toList();
	}

	/**
	 * {@code perSlot} planned as the overlay plans it, at {@code gui}: every label has its text's full width at the plan's
	 * scale, stays in the reasons' row and on its line, covers its slots, and overlaps no other label.
	 */
	private static MovesetHudLayout.ReasonPlan assertReadable(MovesetHudLayout layout, Map<String, String> english,
			List<String> perSlot, int gui) {
		List<String> shorts = perSlot.stream().map(k -> shortened(english, k)).toList();
		MovesetHudLayout.ReasonPlan plan = layout.planReasons(perSlot, shorts, k -> fontWidth(english, k), LINE_HEIGHT,
				TEXT_SCALE, gui);
		String where = perSlot + " at GUI scale " + gui;
		assertTrue(plan.fits(), "a reason is cut: " + where);
		assertTrue(plan.scale() * gui >= 1 && Math.abs(plan.scale() * gui - Math.round(plan.scale() * gui)) < 1.0E-4,
				"the text is not drawn at whole screen pixels: " + where);
		int lineH = MovesetHudLayout.reasonLineHeight(plan.lines());
		assertTrue(LINE_HEIGHT * plan.scale() <= lineH, "the text is taller than its line: " + where);
		long shown = perSlot.stream().filter(java.util.Objects::nonNull).count();
		int covered = 0;
		for (int i = 0; i < plan.labels().size(); i++) {
			MovesetHudLayout.ReasonLabel label = plan.labels().get(i);
			assertTrue(layout.reasons().contains(label.box()), "a label leaves the reasons' row: " + where + " " + label);
			assertTrue(label.box().h() == lineH && label.line() < plan.lines(), "a label is off its line: " + where);
			assertTrue(label.box().x() <= layout.slots().get(label.first()).x()
					&& label.box().right() >= layout.slots().get(label.last()).right(), "a label leaves its slots: " + where);
			assertTrue(label.box().w() - 2 >= fontWidth(english, label.reason()) * plan.scale() - 1.0E-3,
					"a label is too narrow for its words: " + where + " " + label);
			covered += label.last() - label.first() + 1;
			for (int j = i + 1; j < plan.labels().size(); j++)
				assertFalse(label.box().overlaps(plan.labels().get(j).box()), "two labels overlap: " + where);
		}
		assertEquals(shown, covered, "a reason has no label: " + where);
		return plan;
	}

	/** The case found in the client: the guard's "no floor near" beside the form's "graft the Blade", both in full. */
	@Test
	void theFormsReasonAndTheGuardsAreBothReadInFull() {
		Map<String, String> english = english();
		MovesetHudLayout layout = MovesetHudLayout.at(10, 10);
		for (int gui : GUI_SCALES) {
			MovesetHudLayout.ReasonPlan plan = assertReadable(layout, english,
					Arrays.asList(null, null, REASON + "no_floor", REASON + "flick_graft_blade"), gui);
			for (MovesetHudLayout.ReasonLabel label : plan.labels())
				assertFalse(label.reason().endsWith(".short"), "the full lines fit, but a short one was drawn at " + gui);
		}
	}

	/**
	 * Every pair and every triple of reasons the panel can show at once, from the real lines: the heavy's (a reason or a
	 * form's finisher name), the guard's, and the movement's (its own, or the form's when it has none). Lights report no
	 * reason. Each is read in full at GUI scales 2 to 4.
	 */
	@Test
	void twoAndThreeReasonsAtOnceAreEachReadInFull() {
		Map<String, String> english = english();
		MovesetHudLayout layout = MovesetHudLayout.at(10, 10);
		List<String> moves = keys(english, REASON, false), flicks = keys(english, REASON, true);
		List<String> heavy = new ArrayList<>(moves);
		heavy.addAll(keys(english, FINISHER, false));
		List<String> move = new ArrayList<>(moves);
		move.addAll(flicks);
		assertFalse(flicks.isEmpty() || moves.isEmpty(), "no reasons found in en_us.json");
		for (int gui : GUI_SCALES) {
			for (String h : heavy) for (String g : moves) assertReadable(layout, english, Arrays.asList(null, h, g, null), gui);
			for (String h : heavy) for (String m : move) assertReadable(layout, english, Arrays.asList(null, h, null, m), gui);
			for (String g : moves) for (String m : move) assertReadable(layout, english, Arrays.asList(null, null, g, m), gui);
			for (String h : heavy) for (String g : moves) for (String m : move)
				assertReadable(layout, english, Arrays.asList(null, h, g, m), gui);
		}
	}
}

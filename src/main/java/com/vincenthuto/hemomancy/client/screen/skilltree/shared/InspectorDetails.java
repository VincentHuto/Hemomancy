package com.vincenthuto.hemomancy.client.screen.skilltree.shared;

import com.vincenthuto.hemomancy.client.screen.skilltree.util.ScreenDrawUtils;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The compact pieces the recipe-map inspector writes its details with: wrapped lines, a rule, a labelled
 * row of slots (what goes in, then what comes out) and titled slot grids with counts. Every piece returns
 * the y below it, and a measuring instance draws nothing, so one pass both draws the details and says how
 * tall they are. Slots record hover targets that {@link #renderTooltip} names on hover.
 */
final class InspectorDetails {
	static final int SLOT = 18;
	private static final int LINE = 9;
	private static final int GROUP_GAP = 12;
	private static final int PAIR_GAP = 8;
	private static final int WELL_DARK = 0xFF1A0606;
	private static final int WELL = 0xFF120404;
	private static final int WELL_LIGHT = 0xFF3A1414;

	/** A hover target and the lines it explains itself with. */
	record Hotspot(int x, int y, int w, int h, List<Component> lines) {}

	/** An item shown in a slot: its count drawn over it, its name on hover. */
	record Slot(ItemStack stack, int count, Component name) {
		static Slot of(ItemStack stack) {
			return new Slot(stack, stack.getCount(), stack.getHoverName());
		}
	}

	private final GuiGraphics gfx;
	private final Font font;
	private final List<Hotspot> hotspots;
	private final int separator;
	private final int clipTop;
	private final int clipBottom;
	private int cornerIndent;
	private int cornerBottom = Integer.MIN_VALUE;

	private InspectorDetails(GuiGraphics gfx, Font font, List<Hotspot> hotspots, int separator,
			int clipTop, int clipBottom) {
		this.gfx = gfx;
		this.font = font;
		this.hotspots = hotspots;
		this.separator = separator;
		this.clipTop = clipTop;
		this.clipBottom = clipBottom;
	}

	static InspectorDetails measuring(Font font) {
		return new InspectorDetails(null, font, new ArrayList<>(), 0, 0, 0);
	}

	static InspectorDetails drawing(GuiGraphics gfx, Font font, List<Hotspot> hotspots, int separator,
			int clipTop, int clipBottom) {
		return new InspectorDetails(gfx, font, hotspots, separator, clipTop, clipBottom);
	}

	/**
	 * Moves any text that starts above {@code untilY} right by {@code indent}, clear of the panel's collapse
	 * tab in its top-left corner.
	 */
	InspectorDetails cornerIndent(int indent, int untilY) {
		this.cornerIndent = indent;
		this.cornerBottom = untilY;
		return this;
	}

	/** The heading. */
	int title(Component text, int x, int y, int w, int color) {
		return lines(text, x, y, w, color);
	}

	Font font() { return font; }

	boolean draws() { return gfx != null; }

	/** Wrapped text in {@code color} (a style colour on the component wins). */
	int lines(Component text, int x, int y, int w, int color) {
		if (y < cornerBottom) {
			x += cornerIndent;
			w -= cornerIndent;
		}
		for (FormattedCharSequence line : font.split(text, Math.max(1, w))) {
			if (gfx != null) gfx.drawString(font, line, x, y, color);
			y += LINE;
		}
		return y;
	}

	/**
	 * Facts two to a row wherever two neighbours each fit half the width; a long one takes its own line(s).
	 * A wide panel spends half the height on them.
	 */
	int pairs(List<Component> items, int x, int y, int w, int color) {
		int column = (w - PAIR_GAP) / 2;
		int i = 0;
		while (i < items.size()) {
			Component first = items.get(i);
			Component second = i + 1 < items.size() ? items.get(i + 1) : null;
			if (second != null && font.width(first) <= column && font.width(second) <= column) {
				if (gfx != null) {
					gfx.drawString(font, first, x, y, color);
					gfx.drawString(font, second, x + column + PAIR_GAP, y, color);
				}
				y += LINE;
				i += 2;
			} else {
				y = lines(first, x, y, w, color);
				i++;
			}
		}
		return y;
	}

	int rule(int x, int y, int w) {
		y += 2;
		if (gfx != null) gfx.fill(x, y, x + w, y + 1, separator);
		return y + 5;
	}

	/**
	 * A titled run of slots. {@code joiner} is drawn before the group ("+" or an arrow) when it follows
	 * another on the same row; null leaves a plain gap.
	 */
	record Group(Component title, List<Slot> slots, String joiner) {}

	/**
	 * Groups laid left to right, each its title over its slots, wrapping to a new row when the next would
	 * run past the width. A group wider than the whole width breaks its slots over several rows.
	 */
	int groups(List<Group> groups, int x, int y, int w) {
		int cx = x;
		int rowY = y;
		int rowH = 0;
		boolean any = false;
		for (Group group : groups) {
			if (group.slots().isEmpty()) continue;
			int perRow = Math.max(1, Math.min(group.slots().size(), (w - 1) / SLOT));
			int slotRows = (group.slots().size() + perRow - 1) / perRow;
			int groupW = Math.max(font.width(group.title()), perRow * SLOT);
			int groupH = LINE + slotRows * SLOT + 1;
			String joiner = group.joiner();
			int joinW = joiner == null ? GROUP_GAP : font.width(joiner) + 8;
			if (any && cx + joinW + groupW > x + w) {
				cx = x;
				rowY += rowH + 3;
				rowH = 0;
			} else if (any) {
				if (gfx != null && joiner != null) gfx.drawString(font, joiner, cx + 4, rowY + LINE + 5, 0xFF888888);
				cx += joinW;
			}
			if (gfx != null) gfx.drawString(font, group.title(), cx, rowY, 0xFF888888);
			for (int i = 0; i < group.slots().size(); i++) {
				slot(group.slots().get(i), cx + 1 + (i % perRow) * SLOT, rowY + LINE + 1 + (i / perRow) * SLOT);
			}
			cx += groupW;
			rowH = Math.max(rowH, groupH);
			any = true;
		}
		return any ? rowY + rowH + 4 : y;
	}

	private void slot(Slot slot, int sx, int sy) {
		if (gfx == null) return;
		ScreenDrawUtils.drawSlotWell(gfx, sx, sy, WELL_DARK, WELL, WELL_LIGHT);
		gfx.renderItem(slot.stack(), sx, sy);
		gfx.renderItemDecorations(font, slot.stack(), sx, sy, slot.count() > 1 ? String.valueOf(slot.count()) : "");
		int top = Math.max(sy - 1, clipTop);
		int bottom = Math.min(sy + 17, clipBottom);
		if (bottom <= top) return;
		List<Component> tip = new ArrayList<>();
		tip.add(slot.name().copy().withStyle(s -> s.withColor(0xFFFFFF)));
		if (slot.count() > 1) tip.add(Component.literal("×" + slot.count()).withStyle(s -> s.withColor(0xCC5555)));
		hotspots.add(new Hotspot(sx - 1, top, SLOT, bottom - top, tip));
	}

	/** Names the slot under the pointer, if any. */
	static void renderTooltip(GuiGraphics gfx, Font font, List<Hotspot> hotspots, int mouseX, int mouseY) {
		for (Hotspot spot : hotspots) {
			if (mouseX >= spot.x() && mouseX < spot.x() + spot.w()
					&& mouseY >= spot.y() && mouseY < spot.y() + spot.h()) {
				gfx.pose().pushPose();
				gfx.pose().translate(0, 0, 900);
				gfx.renderComponentTooltip(font, spot.lines(), mouseX, mouseY);
				gfx.pose().popPose();
				return;
			}
		}
	}
}

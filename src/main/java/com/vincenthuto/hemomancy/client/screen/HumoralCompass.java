package com.vincenthuto.hemomancy.client.screen;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralRules;
import net.minecraft.client.gui.GuiGraphics;

import javax.annotation.Nullable;

/**
 * The humoral compass, shared by the Scrying constitution tab and the Transfusion Chair: the two axes, the outer ring,
 * the Leaning and Eukrasia rings, the eight Tempers at their points and where a body lands. Given a second reading, it
 * also draws where the body would land after, as a hollow point joined to the first by a one-pixel line.
 */
public final class HumoralCompass {
	private static final int RIM = 0xFF5C1010;
	private static final int DARK = 0xFF1A0404;
	private static final int LEANING = 0xFFE06C6C;
	private static final int EUKRASIA = 0xFF86D986;
	private static final int POINT = 0xFFFFFFFF;
	private static final int AFTER = 0xFFE8C8C8;
	private static final int TRAIL = 0xFFB89090;

	private HumoralCompass() {
	}

	public static void draw(GuiGraphics graphics, int cx, int cy, int radius, HumoralReading now, @Nullable HumoralReading after) {
		graphics.hLine(cx - radius, cx + radius, cy, DARK);
		graphics.vLine(cx, cy - radius, cy + radius, DARK);
		drawRing(graphics, cx, cy, radius, RIM);
		drawRing(graphics, cx, cy, Math.round(radius * HumoralRules.LEANING_EDGE), LEANING);
		drawRing(graphics, cx, cy, Math.round(radius * HumoralRules.EUKRASIA_EDGE), EUKRASIA);
		for (EnumBloodTemper temper : EnumBloodTemper.values()) {
			double angle = Math.toRadians(HumoralRules.angle(temper));
			int px = cx + (int) Math.round(Math.cos(angle) * radius);
			int py = cy - (int) Math.round(Math.sin(angle) * radius);
			graphics.fill(px - 3, py - 3, px + 3, py + 3, DARK);
			graphics.fill(px - 2, py - 2, px + 2, py + 2, 0xFF000000 | temper.getColor().getColor());
		}
		int px = cx + Math.round(now.x() * radius);
		int py = cy - Math.round(now.y() * radius);
		if (after != null) {
			int ax = cx + Math.round(after.x() * radius);
			int ay = cy - Math.round(after.y() * radius);
			drawTrail(graphics, px, py, ax, ay);
			graphics.fill(ax - 2, ay - 2, ax + 3, ay + 3, AFTER);
			graphics.fill(ax - 1, ay - 1, ax + 2, ay + 2, DARK);
		}
		graphics.fill(px - 2, py - 2, px + 3, py + 3, DARK);
		graphics.fill(px - 1, py - 1, px + 2, py + 2, POINT);
	}

	private static void drawRing(GuiGraphics graphics, int cx, int cy, int radius, int color) {
		for (int i = 0; i < 72; i++) {
			double angle = i * Math.PI * 2 / 72;
			int px = cx + (int) Math.round(Math.cos(angle) * radius);
			int py = cy + (int) Math.round(Math.sin(angle) * radius);
			graphics.fill(px, py, px + 1, py + 1, color);
		}
	}

	/** A one-pixel line from one point to the other, a pixel a step along its longer run. */
	private static void drawTrail(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
		int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
		for (int i = 0; i <= steps; i++) {
			float t = steps == 0 ? 0.0F : i / (float) steps;
			int x = Math.round(x0 + (x1 - x0) * t);
			int y = Math.round(y0 + (y1 - y0) * t);
			graphics.fill(x, y, x + 1, y + 1, TRAIL);
		}
	}
}

package com.vincenthuto.hemomancy.client.screen.skilltree.shared;

import com.vincenthuto.hemomancy.client.screen.skilltree.util.HarbingerChromeRenderer;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ProgressScreenContext;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ScreenDrawUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Common visual chrome for the Rites and Crafting recipe-map inspectors. */
public final class RecipeMapInspectorView {
	private static final int TOGGLE_WIDTH = 18;
	private static final int TOGGLE_HEIGHT = 20;
	private static final String PREVIEW_HINT = "screen.hemomancy.recipe_map_inspector_view.drag_preview_to_rotate";
	private static final String LAYER_ALL = "screen.hemomancy.recipe_map_inspector_view.layer_all";
	private static final String LAYER_Y = "screen.hemomancy.recipe_map_inspector_view.layer_y";
	private static final String LAYER_UP = "screen.hemomancy.screen_draw_utils.layer_up";
	private static final String LAYER_DOWN = "screen.hemomancy.screen_draw_utils.layer_down";

	private RecipeMapInspectorView() {}

	public static void drawChrome(GuiGraphics gfx, ProgressScreenContext ctx,
			RecipeMapInspectorLayout layout, int backgroundColor, int accentColor,
			int mouseX, int mouseY) {
		RecipeMapInspectorLayout.IntRect panel = layout.panel();
		gfx.fill(panel.left(), panel.top(), panel.right(), panel.bottom(), backgroundColor);
		ScreenDrawUtils.drawSimpleBorder(gfx, panel.left(), panel.top(), panel.width(), panel.height(), accentColor);
		HarbingerChromeRenderer.drawFrame(gfx, panel.left(), panel.top(), panel.width(), panel.height(), accentColor,
				HarbingerChromeRenderer.State.ACTIVE);
		ScreenDrawUtils.drawSidebarToggleTab(gfx, ctx.font(), panel.left(), panel.top(),
				TOGGLE_WIDTH, TOGGLE_HEIGHT, layout.expanded(), layout.isOverToggle(mouseX, mouseY),
				0xDD1A0505, 0x99120303, accentColor, 0xFF444444, 0xFFEEDDFF, 0xFF888888);
		HarbingerChromeRenderer.drawFrame(gfx, panel.left(), panel.top(), TOGGLE_WIDTH, TOGGLE_HEIGHT, accentColor,
				layout.isOverToggle(mouseX, mouseY) ? HarbingerChromeRenderer.State.HOVERED
						: HarbingerChromeRenderer.State.IDLE);
	}

	public static void drawPreviewControls(GuiGraphics gfx, ProgressScreenContext ctx,
			RecipeMapInspectorLayout layout, int maxLayer, int visibleLayer, int accentColor,
			int mouseX, int mouseY) {
		RecipeMapInspectorLayout.IntRect preview = layout.previewContent();
		// The layer controls sit in one row in the corner, so even a short preview keeps them.
		if (maxLayer > 0) {
			RecipeMapInspectorLayout.IntRect up = layout.layerUpButton();
			RecipeMapInspectorLayout.IntRect down = layout.layerDownButton();
			boolean upHovered = up.contains(mouseX, mouseY);
			boolean downHovered = down.contains(mouseX, mouseY);
			ScreenDrawUtils.drawNavButton(gfx, ctx.font(), up.left(), up.top(), up.width(), up.height(), "▲",
					upHovered, accentColor);
			ScreenDrawUtils.drawNavButton(gfx, ctx.font(), down.left(), down.top(), down.width(), down.height(), "▼",
					downHovered, accentColor);
			HarbingerChromeRenderer.drawFrame(gfx, up.left(), up.top(), up.width(), up.height(), accentColor,
					upHovered ? HarbingerChromeRenderer.State.HOVERED : HarbingerChromeRenderer.State.IDLE);
			HarbingerChromeRenderer.drawFrame(gfx, down.left(), down.top(), down.width(), down.height(), accentColor,
					downHovered ? HarbingerChromeRenderer.State.HOVERED : HarbingerChromeRenderer.State.IDLE);
			Component label = visibleLayer < 0 ? Component.translatable(LAYER_ALL)
					: Component.translatable(LAYER_Y, visibleLayer + 1);
			gfx.drawCenteredString(ctx.font(), label, layout.layerLabelX(), up.top() + 4, 0xFFAAAAAA);
			if (upHovered) gfx.renderTooltip(ctx.font(), Component.translatable(LAYER_UP), mouseX, mouseY);
			else if (downHovered) gfx.renderTooltip(ctx.font(), Component.translatable(LAYER_DOWN), mouseX, mouseY);
		}
		// The hint sits at the top of the preview and shows only while the pointer is over it.
		if (preview.contains(mouseX, mouseY)) {
			var hintLines = ctx.font().split(Component.translatable(PREVIEW_HINT), preview.width() - 8);
			int hintY = preview.top() + 1;
			for (var line : hintLines) {
				gfx.drawCenteredString(ctx.font(), line, preview.left() + preview.width() / 2, hintY, 0x99888888);
				hintY += 9;
			}
		}
		RecipeMapInspectorLayout.IntRect info = layout.info();
		gfx.fill(info.left() + 8, info.bottom(), info.right() - 8, info.bottom() + 1,
				(accentColor & 0x00FFFFFF) | 0x66000000);
	}

	/** A thin scroll track at {@code x}, shown only when the column overflows. */
	public static void drawScrollbar(GuiGraphics gfx, int x, int top, int bottom,
			int scroll, int maxScroll, int contentHeight, int accentColor) {
		int trackH = bottom - top;
		if (maxScroll <= 0 || trackH <= 0 || contentHeight <= 0) return;
		gfx.fill(x, top, x + 2, bottom, 0x33FFFFFF);
		int thumbH = Math.max(12, trackH * trackH / contentHeight);
		int thumbY = top + (trackH - thumbH) * scroll / maxScroll;
		gfx.fill(x, thumbY, x + 2, thumbY + thumbH, (accentColor & 0x00FFFFFF) | 0xDD000000);
	}
}

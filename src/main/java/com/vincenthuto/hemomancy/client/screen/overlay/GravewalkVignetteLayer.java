package com.vincenthuto.hemomancy.client.screen.overlay;

import com.vincenthuto.hemomancy.client.data.GravewalkClientState;
import com.vincenthuto.hemomancy.client.event.GravewalkClientEvents;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/**
 * The walker's own view while Gravewalk carries them under the ground (blood moveset, stage 3): a subtle vignette of
 * dark soil closing in from the screen's edges, partly clear, so the walk reads as being under without hiding where it
 * goes. First person only; it eases in over the sink and out at the rise. One HUD layer
 * ({@code GuiLayerRegistrar}, {@code hemomancy:gravewalk_vignette}).
 */
public final class GravewalkVignetteLayer {
	/** Dark soil, and how dark the edges get (alpha 0 to 255) at the top and bottom and at the sides. */
	private static final int SOIL = 0x1A0F0A;
	private static final int EDGE_ALPHA = 0x8C, SIDE_ALPHA = 0x70, WASH_ALPHA = 0x12;
	/** How far in from each edge the soil reaches, as a share of the screen. */
	private static final float REACH = 0.26F;
	private static final int STRIPS = 18;

	private GravewalkVignetteLayer() {
	}

	public static void render(GuiGraphics gfx, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.level == null || !mc.options.getCameraType().isFirstPerson() || !GravewalkClientEvents.hidden(player)) return;
		GravewalkClientState.Walk walk = GravewalkClientState.of(player);
		float since = walk == null ? GravewalkRules.SINK_END
				: (float) (AnimationTime.gameTime(mc.level, (double) partialTick) - walk.heardAt());
		float strength = walk != null && walk.phase() == GravewalkRules.Phase.SINK ? HemoEasing.smoothstep(since / GravewalkRules.SINK_END) : 1.0F;
		if (strength <= 0.01F) return;
		int width = gfx.guiWidth(), height = gfx.guiHeight();
		int band = Math.max(1, Math.round(height * REACH));
		int edge = colour(EDGE_ALPHA * strength), clear = colour(0);
		gfx.fill(0, 0, width, height, colour(WASH_ALPHA * strength));
		gfx.fillGradient(0, 0, width, band, edge, clear);
		gfx.fillGradient(0, height - band, width, height, clear, edge);
		// The sides in strips, each a little clearer toward the middle.
		int side = Math.max(1, Math.round(width * REACH));
		for (int i = 0; i < STRIPS; i++) {
			float t = 1.0F - i / (float) STRIPS;
			int alpha = colour(SIDE_ALPHA * strength * t * t);
			int x0 = side * i / STRIPS, x1 = side * (i + 1) / STRIPS;
			gfx.fill(x0, 0, x1, height, alpha);
			gfx.fill(width - x1, 0, width - x0, height, alpha);
		}
	}

	private static int colour(float alpha) {
		return (Math.round(Math.max(0.0F, Math.min(255.0F, alpha))) << 24) | SOIL;
	}
}

package com.vincenthuto.hemomancy.client.render.world.looks.flammeus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Furnace Veins, the channel and the held pools: the {@code FURNACE} cue. It draws the old look until Flammeus
 * rebuilds it.
 */
public final class FurnaceVeinsLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

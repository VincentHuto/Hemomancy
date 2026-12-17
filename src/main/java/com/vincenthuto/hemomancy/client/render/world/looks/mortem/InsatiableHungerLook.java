package com.vincenthuto.hemomancy.client.render.world.looks.mortem;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Insatiable Hunger's spirals and collapse (R cast): the {@code HUNGER}, {@code HUNGER_COLLAPSE} cues. It draws the
 * old look until Mortem rebuilds it.
 */
public final class InsatiableHungerLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

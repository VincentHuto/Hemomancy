package com.vincenthuto.hemomancy.client.render.world.looks.mortem;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * The Hunger's draw and bite (Insatiable Hunger's moveset heavy): the {@code HUNGER_DRAW}, {@code HUNGER_BITE} cues.
 * It draws the old look until Mortem rebuilds it.
 */
public final class HungerDrawLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

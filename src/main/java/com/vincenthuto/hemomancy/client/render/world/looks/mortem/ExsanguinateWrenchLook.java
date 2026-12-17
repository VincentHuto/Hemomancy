package com.vincenthuto.hemomancy.client.render.world.looks.mortem;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Exsanguinate's wrench (the Hunger's accent): the {@code HUNGER_WRENCH} cue. It draws the old look until Mortem
 * rebuilds it.
 */
public final class ExsanguinateWrenchLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

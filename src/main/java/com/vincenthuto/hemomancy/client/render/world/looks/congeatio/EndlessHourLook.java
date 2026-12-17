package com.vincenthuto.hemomancy.client.render.world.looks.congeatio;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * The Endless Hour's field, preservation and stillness (the Saint gift): the {@code HOUR_FIELD}, {@code
 * HOUR_PRESERVE}, {@code HOUR_STILL} cues. It draws the old look until Congeatio rebuilds it.
 */
public final class EndlessHourLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

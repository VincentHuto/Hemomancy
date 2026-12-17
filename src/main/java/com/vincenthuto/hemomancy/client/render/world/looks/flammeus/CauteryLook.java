package com.vincenthuto.hemomancy.client.render.world.looks.flammeus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Cautery's guard, drink and vent (the moveset guard): the {@code CAUTERY_GUARD}, {@code CAUTERY_DRINK}, {@code
 * CAUTERY_VENT} cues. It draws the old look until Flammeus rebuilds it.
 */
public final class CauteryLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

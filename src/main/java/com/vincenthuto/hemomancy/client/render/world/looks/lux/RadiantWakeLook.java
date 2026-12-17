package com.vincenthuto.hemomancy.client.render.world.looks.lux;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Radiant Wake's wings (R channel): the {@code RADIANT_WAKE} cue. It draws the old look until Lux rebuilds it.
 */
public final class RadiantWakeLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

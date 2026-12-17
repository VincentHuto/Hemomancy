package com.vincenthuto.hemomancy.client.render.world.looks.lux;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * The Unclosing Eye's charge, beam, aperture and growth (the Saint gift): the {@code EYE_CHARGE}, {@code EYE_BEAM},
 * {@code EYE_APERTURE}, {@code EYE_GROWTH} cues. It draws the old look until Lux rebuilds it.
 */
public final class UnclosingEyeLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

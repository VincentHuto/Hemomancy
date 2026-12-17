package com.vincenthuto.hemomancy.client.render.world.looks.plain;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Living Land's strike and gather (the plain kit's heavy): the {@code ANIMUS_IMPACT}, {@code ANIMUS_CONJURE} cues.
 * It draws the old look until plain blood rebuilds it.
 */
public final class LivingLandLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

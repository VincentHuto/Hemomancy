package com.vincenthuto.hemomancy.client.render.world.looks.congeatio;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Crystalline Bloom's spend: the {@code CRYSTALLINE_BLOOM} cue. It draws the old look until Congeatio rebuilds it.
 */
public final class CrystallineBloomLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

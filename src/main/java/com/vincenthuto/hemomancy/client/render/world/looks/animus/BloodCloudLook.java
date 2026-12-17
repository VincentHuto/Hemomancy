package com.vincenthuto.hemomancy.client.render.world.looks.animus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Blood Cloud, the R cast and the heavy family's cloud: the {@code CLOUD} cue. It draws the old look until Animus
 * rebuilds it.
 */
public final class BloodCloudLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

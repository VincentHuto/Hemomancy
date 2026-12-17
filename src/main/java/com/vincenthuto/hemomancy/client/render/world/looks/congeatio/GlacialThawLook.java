package com.vincenthuto.hemomancy.client.render.world.looks.congeatio;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Frozen cruor breaking (Glacial Grasp's thaw and squeeze): the {@code CRUOR_BREAK} cue. It draws the old look until
 * Congeatio rebuilds it.
 */
public final class GlacialThawLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

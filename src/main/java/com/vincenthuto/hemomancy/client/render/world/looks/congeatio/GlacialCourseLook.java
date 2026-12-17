package com.vincenthuto.hemomancy.client.render.world.looks.congeatio;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * The Glacial Course (the moveset movement): the {@code GLACIAL_COURSE} cue. It draws the old look until Congeatio
 * rebuilds it.
 */
public final class GlacialCourseLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

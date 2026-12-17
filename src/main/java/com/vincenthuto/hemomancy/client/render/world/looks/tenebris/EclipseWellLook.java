package com.vincenthuto.hemomancy.client.render.world.looks.tenebris;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Eclipse Well's charge and well: the {@code WELL}, {@code WELL_CHARGE} cues. It draws the old look until Tenebris
 * rebuilds it.
 */
public final class EclipseWellLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

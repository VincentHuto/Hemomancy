package com.vincenthuto.hemomancy.client.render.world.looks.ferric;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Sanguine Magnetism's field: the {@code MAGNET} cue. It draws the old look until Ferric rebuilds it.
 */
public final class SanguineMagnetismLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

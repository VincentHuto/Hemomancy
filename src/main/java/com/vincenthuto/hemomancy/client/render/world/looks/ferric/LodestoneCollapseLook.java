package com.vincenthuto.hemomancy.client.render.world.looks.ferric;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Lodestone Collapse's pull, crush and sink: the {@code LODESTONE_COLLAPSE} cue. It draws the old look until Ferric
 * rebuilds it.
 */
public final class LodestoneCollapseLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

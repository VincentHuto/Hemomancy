package com.vincenthuto.hemomancy.client.render.world.looks.flammeus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Cauterizing Rebuke's seam (R cast): the {@code CAUTERIZE} cue. It draws the old look until Flammeus rebuilds it.
 */
public final class CauterizingRebukeLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

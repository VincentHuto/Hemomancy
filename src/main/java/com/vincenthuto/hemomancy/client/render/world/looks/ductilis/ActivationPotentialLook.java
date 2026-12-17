package com.vincenthuto.hemomancy.client.render.world.looks.ductilis;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Activation Potential's charge: the {@code LIGHTNING_CHARGE} cue. It draws the old look until Ductilis rebuilds it.
 */
public final class ActivationPotentialLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

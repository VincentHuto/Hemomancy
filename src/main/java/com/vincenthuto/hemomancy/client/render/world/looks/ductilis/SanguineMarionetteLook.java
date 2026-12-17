package com.vincenthuto.hemomancy.client.render.world.looks.ductilis;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Sanguine Marionette's strings and orders (and the leashes that share them): the {@code MARIONETTE_TETHER}, {@code
 * MARIONETTE_ORDER} cues. It draws the old look until Ductilis rebuilds it.
 */
public final class SanguineMarionetteLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

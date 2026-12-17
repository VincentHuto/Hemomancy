package com.vincenthuto.hemomancy.client.render.world.looks.lux;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * The Specular Pane and its returns (the moveset guard): the {@code SPECULAR_PANE}, {@code PANE_RETURN} cues. It
 * draws the old look until Lux rebuilds it.
 */
public final class SpecularPaneLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

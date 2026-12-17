package com.vincenthuto.hemomancy.client.render.world.looks.lux;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Hematic Flare's Reveal (R cast): the {@code FLARE} cue. It draws the old look until Lux rebuilds it.
 */
public final class HematicFlareLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

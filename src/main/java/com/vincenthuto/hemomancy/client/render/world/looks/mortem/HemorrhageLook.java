package com.vincenthuto.hemomancy.client.render.world.looks.mortem;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Hemorrhage's wound (R cast): the {@code WOUND} cue. It draws the old look until Mortem rebuilds it.
 */
public final class HemorrhageLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

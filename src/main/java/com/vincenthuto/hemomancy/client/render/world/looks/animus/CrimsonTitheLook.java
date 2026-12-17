package com.vincenthuto.hemomancy.client.render.world.looks.animus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Crimson Tithe's chain, vessel and release (the Saint gift): the {@code TITHE_CHAIN}, {@code TITHE_VESSEL}, {@code
 * TITHE_RELEASE} cues. It draws the old look until Animus rebuilds it.
 */
public final class CrimsonTitheLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

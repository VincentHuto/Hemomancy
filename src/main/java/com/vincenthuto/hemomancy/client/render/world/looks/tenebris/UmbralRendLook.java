package com.vincenthuto.hemomancy.client.render.world.looks.tenebris;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Umbral Rend's tear: the {@code UMBRAL_REND} cue. It draws the old look until Tenebris rebuilds it.
 */
public final class UmbralRendLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

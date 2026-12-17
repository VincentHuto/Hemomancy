package com.vincenthuto.hemomancy.client.render.world.looks.tenebris;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Umbral Step's shade step and its tears: the {@code SHADE_STEP}, {@code TELEPORT}, {@code UMBRA_ARRIVAL} cues. It
 * draws the old look until Tenebris rebuilds it.
 */
public final class UmbralStepLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

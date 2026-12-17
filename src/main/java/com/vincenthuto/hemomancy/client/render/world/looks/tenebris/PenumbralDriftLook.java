package com.vincenthuto.hemomancy.client.render.world.looks.tenebris;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Penumbral Drift's veil (also Void Shroud's R cast): the {@code VEIL} cue. It draws the old look until Tenebris
 * rebuilds it.
 */
public final class PenumbralDriftLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

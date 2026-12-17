package com.vincenthuto.hemomancy.client.render.world.looks.ductilis;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Deadly Gaze's charge, grip and slam (R cast and the Stare): the {@code GAZE_CHARGE}, {@code GAZE_GRIP}, {@code
 * GAZE_SLAM} cues. It draws the old look until Ductilis rebuilds it.
 */
public final class DeadlyGazeLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

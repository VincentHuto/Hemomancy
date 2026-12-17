package com.vincenthuto.hemomancy.client.render.world.looks.congeatio;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Glacial Grasp's ice and frost advance (R cast and the freeze): the {@code ICE}, {@code FROST_ADVANCE} cues. It
 * draws the old look until Congeatio rebuilds it.
 */
public final class GlacialGraspLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

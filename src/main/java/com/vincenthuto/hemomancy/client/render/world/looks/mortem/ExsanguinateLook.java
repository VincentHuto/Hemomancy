package com.vincenthuto.hemomancy.client.render.world.looks.mortem;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Exsanguinate's burst (R cast; also the bell's hits and the Sickle's drain burst): the {@code MORTEM_BURST} cue. It
 * draws the old look until Mortem rebuilds it.
 */
public final class ExsanguinateLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

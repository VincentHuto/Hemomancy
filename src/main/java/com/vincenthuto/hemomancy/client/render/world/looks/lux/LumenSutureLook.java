package com.vincenthuto.hemomancy.client.render.world.looks.lux;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Lumen Suture's mending streams: the {@code LUX_MENDING} cue. It draws the old look until Lux rebuilds it.
 */
public final class LumenSutureLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

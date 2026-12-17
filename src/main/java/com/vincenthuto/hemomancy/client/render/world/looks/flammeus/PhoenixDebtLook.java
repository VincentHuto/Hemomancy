package com.vincenthuto.hemomancy.client.render.world.looks.flammeus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Phoenix Debt's armed heart and eruption: the {@code PHOENIX}, {@code PHOENIX_READY} cues. It draws the old look
 * until Flammeus rebuilds it.
 */
public final class PhoenixDebtLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

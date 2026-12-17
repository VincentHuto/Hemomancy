package com.vincenthuto.hemomancy.client.render.world.looks.flammeus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * The vitric seed: held, annealed and its burst (the moveset heavy): the {@code VITRIC_SEED}, {@code
 * VITRIC_SEED_ANNEALED}, {@code VITRIC_SEED_BURST} cues. It draws the old look until Flammeus rebuilds it.
 */
public final class VitricSeedLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

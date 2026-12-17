package com.vincenthuto.hemomancy.client.render.world.looks.mortem;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Bloom of Rot's field, ignition and colony (the Saint gift): the {@code BLOOM_FIELD}, {@code BLOOM_IGNITION},
 * {@code BLOOM_COLONY} cues. It draws the old look until Mortem rebuilds it.
 */
public final class BloomOfRotLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

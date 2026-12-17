package com.vincenthuto.hemomancy.client.render.world.looks.flammeus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Crimson Flame Conjuration's flame, R cast, Flame Kindle and each painted cell: the {@code FLAME_CONJURE} cue. It
 * draws the old look until Flammeus rebuilds it.
 */
public final class CrimsonFlameConjurationLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

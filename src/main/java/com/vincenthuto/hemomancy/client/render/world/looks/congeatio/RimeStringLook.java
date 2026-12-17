package com.vincenthuto.hemomancy.client.render.world.looks.congeatio;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * The rime string's burst (the moveset light): the {@code RIME_SPLASH} cue. It draws the old look until Congeatio
 * rebuilds it.
 */
public final class RimeStringLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

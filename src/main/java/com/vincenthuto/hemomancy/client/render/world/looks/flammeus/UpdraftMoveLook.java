package com.vincenthuto.hemomancy.client.render.world.looks.flammeus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * The Updraft's launch, hang and slam (the moveset movement): the {@code UPDRAFT_LAUNCH}, {@code UPDRAFT_HANG},
 * {@code UPDRAFT_SLAM} cues. It draws the old look until Flammeus rebuilds it.
 */
public final class UpdraftMoveLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

package com.vincenthuto.hemomancy.client.render.world.looks.ferric;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Ferric Recoil's print (the moveset movement): the {@code FERRIC_RECOIL} cue. It draws the old look until Ferric
 * rebuilds it.
 */
public final class FerricRecoilLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

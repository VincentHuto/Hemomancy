package com.vincenthuto.hemomancy.client.render.world.looks.congeatio;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Rimebound Sentence's charge and shackles: the {@code RIMEBOUND}, {@code ICE_CHARGE} cues. It draws the old look
 * until Congeatio rebuilds it.
 */
public final class RimeboundSentenceLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

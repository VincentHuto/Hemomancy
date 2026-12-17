package com.vincenthuto.hemomancy.client.render.world.looks.plain;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Hematic Riposte's parry and strike (the plain guard): the {@code RIPOSTE}, {@code RIPOSTE_STRIKE} cues. It draws
 * the old look until plain blood rebuilds it.
 */
public final class HematicRiposteLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

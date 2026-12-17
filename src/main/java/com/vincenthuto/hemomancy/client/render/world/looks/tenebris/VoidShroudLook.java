package com.vincenthuto.hemomancy.client.render.world.looks.tenebris;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Void Shroud's slip (the moveset guard): the {@code VEIL_SLIP} cue. It draws the old look until Tenebris rebuilds
 * it.
 */
public final class VoidShroudLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

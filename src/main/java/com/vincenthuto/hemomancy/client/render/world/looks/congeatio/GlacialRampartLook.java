package com.vincenthuto.hemomancy.client.render.world.looks.congeatio;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Frozen cruor forming and its surface (Glacial Rampart's blocks): the {@code CRUOR_FORM}, {@code CRUOR_SURFACE}
 * cues. It draws the old look until Congeatio rebuilds it.
 */
public final class GlacialRampartLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

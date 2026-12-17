package com.vincenthuto.hemomancy.client.render.world.looks.animus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Blood Aneurysm's charge and rupture: the {@code ANEURYSM_CHARGE}, {@code ANEURYSM_RUPTURE} cues. It draws the old
 * look until Animus rebuilds it.
 */
public final class BloodAneurysmLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

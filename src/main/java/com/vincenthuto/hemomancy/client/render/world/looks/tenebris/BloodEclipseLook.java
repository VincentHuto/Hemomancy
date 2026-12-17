package com.vincenthuto.hemomancy.client.render.world.looks.tenebris;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Blood Eclipse's field of dark and the snuff's mist: the {@code UMBRAL_FIELD}, {@code UMBRA_MIST} cues. It draws
 * the old look until Tenebris rebuilds it.
 */
public final class BloodEclipseLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

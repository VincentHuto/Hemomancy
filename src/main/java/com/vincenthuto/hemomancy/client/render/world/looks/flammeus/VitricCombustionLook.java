package com.vincenthuto.hemomancy.client.render.world.looks.flammeus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Vitric Combustion's charge and glass burst (R cast): the {@code GLASS}, {@code GLASS_CHARGE} cues. It draws the
 * old look until Flammeus rebuilds it.
 */
public final class VitricCombustionLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

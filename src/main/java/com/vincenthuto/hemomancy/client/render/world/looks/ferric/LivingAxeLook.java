package com.vincenthuto.hemomancy.client.render.world.looks.ferric;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * The Living Axe's lodestone field (its finisher): the {@code LODESTONE_FIELD} cue. It draws the old look until
 * Ferric rebuilds it.
 */
public final class LivingAxeLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

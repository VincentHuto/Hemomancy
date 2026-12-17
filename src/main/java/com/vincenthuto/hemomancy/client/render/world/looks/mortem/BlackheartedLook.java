package com.vincenthuto.hemomancy.client.render.world.looks.mortem;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;

/**
 * Blackhearted's heart and rupture: the {@code BLACK_HEART}, {@code BLACKHEART_RUPTURE} cues. It draws the old look
 * until Mortem rebuilds it.
 */
public final class BlackheartedLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx);
	}
}

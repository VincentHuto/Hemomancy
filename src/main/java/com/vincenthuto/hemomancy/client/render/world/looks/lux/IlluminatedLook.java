package com.vincenthuto.hemomancy.client.render.world.looks.lux;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * The Lux school reaction (Illuminated spent), today Hematic Flare's burst. Held on {@code LUX_LOOK_1}, it draws the
 * shared {@code FLARE} cue's old look until its sender moves to that form and Lux gives it a look of its own.
 */
public final class IlluminatedLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx.withForm(Form.FLARE));
	}

	@Override
	public boolean solidPass() {
		return ManipulationVisualRenderer.drawsSolid(Form.FLARE);
	}

	@Override
	public boolean anchored() {
		return ManipulationVisualRenderer.capturesPose(Form.FLARE);
	}
}

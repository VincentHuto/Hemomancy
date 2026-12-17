package com.vincenthuto.hemomancy.client.render.world.looks.flammeus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Expulsive Updraft's R cast, today Scalding Updraft's column. Held on {@code FLAMMEUS_LOOK_3}, it draws the shared
 * {@code UPDRAFT} cue's old look until its sender moves to that form and Flammeus gives it a look of its own.
 */
public final class ExpulsiveUpdraftLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx.withForm(Form.UPDRAFT));
	}

	@Override
	public boolean solidPass() {
		return ManipulationVisualRenderer.drawsSolid(Form.UPDRAFT);
	}

	@Override
	public boolean anchored() {
		return ManipulationVisualRenderer.capturesPose(Form.UPDRAFT);
	}
}

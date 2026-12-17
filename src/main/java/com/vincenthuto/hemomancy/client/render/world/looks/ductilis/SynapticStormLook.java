package com.vincenthuto.hemomancy.client.render.world.looks.ductilis;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Synaptic Storm's charge, today Activation Potential's. Held on {@code DUCTILIS_LOOK_2}, it draws the shared {@code
 * LIGHTNING_CHARGE} cue's old look until its sender moves to that form and Ductilis gives it a look of its own.
 */
public final class SynapticStormLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx.withForm(Form.LIGHTNING_CHARGE));
	}

	@Override
	public boolean solidPass() {
		return ManipulationVisualRenderer.drawsSolid(Form.LIGHTNING_CHARGE);
	}

	@Override
	public boolean anchored() {
		return ManipulationVisualRenderer.capturesPose(Form.LIGHTNING_CHARGE);
	}
}

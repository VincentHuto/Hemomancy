package com.vincenthuto.hemomancy.client.render.world.looks.ductilis;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * The arc tap (Synaptic Arc Light, the moveset light), today Synaptic Jolt's hit. Held on {@code DUCTILIS_LOOK_1},
 * it draws the shared {@code NERVE_HIT} cue's old look until its sender moves to that form and Ductilis gives it a
 * look of its own.
 */
public final class SynapticArcLightLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx.withForm(Form.NERVE_HIT));
	}

	@Override
	public boolean solidPass() {
		return ManipulationVisualRenderer.drawsSolid(Form.NERVE_HIT);
	}

	@Override
	public boolean anchored() {
		return ManipulationVisualRenderer.capturesPose(Form.NERVE_HIT);
	}
}

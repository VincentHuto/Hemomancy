package com.vincenthuto.hemomancy.client.render.world.looks.animus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Sanguine Tempest (the family's L4 capstone), today Blood Cloud's cloud. Held on {@code ANIMUS_LOOK_3}, it draws
 * the shared {@code CLOUD} cue's old look until its sender moves to that form and Animus gives it a look of its own.
 */
public final class SanguineTempestLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx.withForm(Form.CLOUD));
	}

	@Override
	public boolean solidPass() {
		return ManipulationVisualRenderer.drawsSolid(Form.CLOUD);
	}

	@Override
	public boolean anchored() {
		return ManipulationVisualRenderer.capturesPose(Form.CLOUD);
	}
}

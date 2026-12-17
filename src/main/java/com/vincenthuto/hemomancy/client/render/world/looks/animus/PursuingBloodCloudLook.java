package com.vincenthuto.hemomancy.client.render.world.looks.animus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Pursuing Blood Cloud (the family's L2 form), today Blood Cloud's cloud. Held on {@code ANIMUS_LOOK_2}, it draws
 * the shared {@code CLOUD} cue's old look until its sender moves to that form and Animus gives it a look of its own.
 */
public final class PursuingBloodCloudLook implements ManipulationLook {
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

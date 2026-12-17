package com.vincenthuto.hemomancy.client.render.world.looks.plain;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Venous Cling's grip, today Living Land's gather. Held on {@code PLAIN_LOOK_1}, it draws the shared {@code
 * ANIMUS_CONJURE} cue's old look until its sender moves to that form and plain blood gives it a look of its own.
 */
public final class VenousClingLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx.withForm(Form.ANIMUS_CONJURE));
	}

	@Override
	public boolean solidPass() {
		return ManipulationVisualRenderer.drawsSolid(Form.ANIMUS_CONJURE);
	}

	@Override
	public boolean anchored() {
		return ManipulationVisualRenderer.capturesPose(Form.ANIMUS_CONJURE);
	}
}

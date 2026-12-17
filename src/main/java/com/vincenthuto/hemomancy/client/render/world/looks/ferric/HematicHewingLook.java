package com.vincenthuto.hemomancy.client.render.world.looks.ferric;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Hematic Hewing's cut, today Lode Draw's iron burst. Held on {@code FERRIC_LOOK_1}, it draws the shared {@code
 * FERRIC_IMPACT} cue's old look until its sender moves to that form and Ferric gives it a look of its own.
 */
public final class HematicHewingLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx.withForm(Form.FERRIC_IMPACT));
	}

	@Override
	public boolean solidPass() {
		return ManipulationVisualRenderer.drawsSolid(Form.FERRIC_IMPACT);
	}

	@Override
	public boolean anchored() {
		return ManipulationVisualRenderer.capturesPose(Form.FERRIC_IMPACT);
	}
}

package com.vincenthuto.hemomancy.client.render.world.looks.animus;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * The Living Blade's finisher, today Pressure's shared rupture. Held on {@code ANIMUS_LOOK_4}, it draws the shared
 * {@code RUPTURE} cue's old look until its sender moves to that form and Animus gives it a look of its own.
 */
public final class LivingBladeLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx.withForm(Form.RUPTURE));
	}

	@Override
	public boolean solidPass() {
		return ManipulationVisualRenderer.drawsSolid(Form.RUPTURE);
	}

	@Override
	public boolean anchored() {
		return ManipulationVisualRenderer.capturesPose(Form.RUPTURE);
	}
}

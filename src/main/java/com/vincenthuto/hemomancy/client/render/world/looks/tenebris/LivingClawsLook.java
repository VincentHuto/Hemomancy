package com.vincenthuto.hemomancy.client.render.world.looks.tenebris;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * The Living Claws' hit, today Gloam Laceration's cut. Held on {@code TENEBRIS_LOOK_1}, it draws the shared {@code
 * UMBRA_SLASH} cue's old look until its sender moves to that form and Tenebris gives it a look of its own.
 */
public final class LivingClawsLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx.withForm(Form.UMBRA_SLASH));
	}

	@Override
	public boolean solidPass() {
		return ManipulationVisualRenderer.drawsSolid(Form.UMBRA_SLASH);
	}

	@Override
	public boolean anchored() {
		return ManipulationVisualRenderer.capturesPose(Form.UMBRA_SLASH);
	}
}

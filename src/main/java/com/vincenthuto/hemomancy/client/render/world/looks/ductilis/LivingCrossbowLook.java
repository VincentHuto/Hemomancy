package com.vincenthuto.hemomancy.client.render.world.looks.ductilis;

import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.looks.LookContext;
import com.vincenthuto.hemomancy.client.render.world.looks.ManipulationLook;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * The Living Crossbow's chain finisher, today Hemolymphal Pulse's loop. Held on {@code DUCTILIS_LOOK_3}, it draws
 * the shared {@code NERVE_PULSE} cue's old look until its sender moves to that form and Ductilis gives it a look of
 * its own.
 */
public final class LivingCrossbowLook implements ManipulationLook {
	@Override
	public void draw(LookContext ctx) {
		ManipulationVisualRenderer.drawCue(ctx.withForm(Form.NERVE_PULSE));
	}

	@Override
	public boolean solidPass() {
		return ManipulationVisualRenderer.drawsSolid(Form.NERVE_PULSE);
	}

	@Override
	public boolean anchored() {
		return ManipulationVisualRenderer.capturesPose(Form.NERVE_PULSE);
	}
}

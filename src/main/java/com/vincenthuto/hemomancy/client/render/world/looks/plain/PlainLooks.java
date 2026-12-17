package com.vincenthuto.hemomancy.client.render.world.looks.plain;

import com.vincenthuto.hemomancy.client.render.world.looks.SchoolLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Plain blood's manipulation looks (plain blood: wet, glossy and red), registered by form. A look for a manipulation
 * that shares another's cue today is held on one of the school's reserved forms and draws that cue's old look until
 * its sender moves. The plain kit's looks draw plain blood with no Temper or another Temper set, and Animus with
 * Animus set (the cue's plain bit, sent from the plain split on).
 */
public final class PlainLooks {
	private PlainLooks() {}

	public static void register() {
		var livingLandLook = new LivingLandLook();
		SchoolLooks.register(Form.ANIMUS_IMPACT, livingLandLook);
		SchoolLooks.register(Form.ANIMUS_CONJURE, livingLandLook);
		var hematicRiposteLook = new HematicRiposteLook();
		SchoolLooks.register(Form.RIPOSTE, hematicRiposteLook);
		SchoolLooks.register(Form.RIPOSTE_STRIKE, hematicRiposteLook);
		SchoolLooks.register(Form.PLAIN_LOOK_1, new VenousClingLook());
	}
}

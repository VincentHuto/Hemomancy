package com.vincenthuto.hemomancy.client.render.world.looks.tenebris;

import com.vincenthuto.hemomancy.client.render.world.looks.SchoolLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Tenebris's manipulation looks (ink and shade), registered by form. A look for a manipulation that shares another's
 * cue today is held on one of the school's reserved forms and draws that cue's old look until its sender moves.
 */
public final class TenebrisLooks {
	private TenebrisLooks() {}

	public static void register() {
		SchoolLooks.register(Form.UMBRA_SLASH, new GloamLacerationLook());
		SchoolLooks.register(Form.VEIL_SLIP, new VoidShroudLook());
		SchoolLooks.register(Form.VEIL, new PenumbralDriftLook());
		var umbralStepLook = new UmbralStepLook();
		SchoolLooks.register(Form.SHADE_STEP, umbralStepLook);
		SchoolLooks.register(Form.TELEPORT, umbralStepLook);
		SchoolLooks.register(Form.UMBRA_ARRIVAL, umbralStepLook);
		var bloodEclipseLook = new BloodEclipseLook();
		SchoolLooks.register(Form.UMBRAL_FIELD, bloodEclipseLook);
		SchoolLooks.register(Form.UMBRA_MIST, bloodEclipseLook);
		var eclipseWellLook = new EclipseWellLook();
		SchoolLooks.register(Form.WELL, eclipseWellLook);
		SchoolLooks.register(Form.WELL_CHARGE, eclipseWellLook);
		SchoolLooks.register(Form.UMBRAL_REND, new UmbralRendLook());
		SchoolLooks.register(Form.TENEBRIS_LOOK_1, new LivingClawsLook());
		SchoolLooks.register(Form.TENEBRIS_LOOK_2, new UmbralReversalLook());
	}
}

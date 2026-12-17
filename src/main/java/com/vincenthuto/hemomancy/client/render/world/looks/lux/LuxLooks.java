package com.vincenthuto.hemomancy.client.render.world.looks.lux;

import com.vincenthuto.hemomancy.client.render.world.looks.SchoolLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Lux's manipulation looks (light the body secretes, shaped by lens and prism), registered by form. A look for a
 * manipulation that shares another's cue today is held on one of the school's reserved forms and draws that cue's
 * old look until its sender moves.
 */
public final class LuxLooks {
	private LuxLooks() {}

	public static void register() {
		SchoolLooks.register(Form.FLARE, new HematicFlareLook());
		SchoolLooks.register(Form.FLARE_GLINT, new FlareGlintLook());
		var whiteVerdictLook = new WhiteVerdictLook();
		SchoolLooks.register(Form.WHITE_VERDICT, whiteVerdictLook);
		SchoolLooks.register(Form.VERDICT_CHARGE, whiteVerdictLook);
		SchoolLooks.register(Form.VERDICT, new PrismaticReproofLook());
		SchoolLooks.register(Form.BEACON, new HematicBeaconLook());
		SchoolLooks.register(Form.LUX_MENDING, new LumenSutureLook());
		var specularPaneLook = new SpecularPaneLook();
		SchoolLooks.register(Form.SPECULAR_PANE, specularPaneLook);
		SchoolLooks.register(Form.PANE_RETURN, specularPaneLook);
		SchoolLooks.register(Form.RADIANT_WAKE, new RadiantWakeLook());
		SchoolLooks.register(Form.WAKE_GLIDE, new WakeGlideLook());
		var unclosingEyeLook = new UnclosingEyeLook();
		SchoolLooks.register(Form.EYE_CHARGE, unclosingEyeLook);
		SchoolLooks.register(Form.EYE_BEAM, unclosingEyeLook);
		SchoolLooks.register(Form.EYE_APERTURE, unclosingEyeLook);
		SchoolLooks.register(Form.EYE_GROWTH, unclosingEyeLook);
		SchoolLooks.register(Form.LUX_LOOK_1, new IlluminatedLook());
		SchoolLooks.register(Form.LUX_LOOK_2, new LivingSpearLook());
	}
}

package com.vincenthuto.hemomancy.client.render.world.looks.congeatio;

import com.vincenthuto.hemomancy.client.render.world.looks.SchoolLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Congeatio's manipulation looks (glaze, frost and ice), registered by form. A look for a manipulation that shares
 * another's cue today is held on one of the school's reserved forms and draws that cue's old look until its sender
 * moves.
 */
public final class CongeatioLooks {
	private CongeatioLooks() {}

	public static void register() {
		var glacialGraspLook = new GlacialGraspLook();
		SchoolLooks.register(Form.ICE, glacialGraspLook);
		SchoolLooks.register(Form.FROST_ADVANCE, glacialGraspLook);
		SchoolLooks.register(Form.CRUOR_BREAK, new GlacialThawLook());
		var glacialRampartLook = new GlacialRampartLook();
		SchoolLooks.register(Form.CRUOR_FORM, glacialRampartLook);
		SchoolLooks.register(Form.CRUOR_SURFACE, glacialRampartLook);
		var cryogenicPulseLook = new CryogenicPulseLook();
		SchoolLooks.register(Form.CRYOGENIC_PULSE, cryogenicPulseLook);
		SchoolLooks.register(Form.BONE, cryogenicPulseLook);
		var rimeboundSentenceLook = new RimeboundSentenceLook();
		SchoolLooks.register(Form.RIMEBOUND, rimeboundSentenceLook);
		SchoolLooks.register(Form.ICE_CHARGE, rimeboundSentenceLook);
		SchoolLooks.register(Form.GLACIAL_COURSE, new GlacialCourseLook());
		SchoolLooks.register(Form.CRYSTALLINE_BLOOM, new CrystallineBloomLook());
		SchoolLooks.register(Form.STILLNESS, new AbsoluteStillnessLook());
		SchoolLooks.register(Form.CRUOR_JAVELIN, new CruorJavelinLook());
		SchoolLooks.register(Form.RIME_SPLASH, new RimeStringLook());
		var endlessHourLook = new EndlessHourLook();
		SchoolLooks.register(Form.HOUR_FIELD, endlessHourLook);
		SchoolLooks.register(Form.HOUR_PRESERVE, endlessHourLook);
		SchoolLooks.register(Form.HOUR_STILL, endlessHourLook);
	}
}

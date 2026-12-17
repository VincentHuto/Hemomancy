package com.vincenthuto.hemomancy.client.render.world.looks.animus;

import com.vincenthuto.hemomancy.client.render.world.looks.SchoolLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Animus's manipulation looks (muscle, vessel and tendon), registered by form. A look for a manipulation that shares
 * another's cue today is held on one of the school's reserved forms and draws that cue's old look until its sender
 * moves.
 */
public final class AnimusLooks {
	private AnimusLooks() {}

	public static void register() {
		SchoolLooks.register(Form.BLOOD_SPLASH, new BloodShotLook());
		SchoolLooks.register(Form.MORTAR_CHARGE, new HematicMortarLook());
		SchoolLooks.register(Form.BINDING_HEAVE, new BloodBindingHeaveLook());
		SchoolLooks.register(Form.CLOUD, new BloodCloudLook());
		var bloodAneurysmLook = new BloodAneurysmLook();
		SchoolLooks.register(Form.ANEURYSM_CHARGE, bloodAneurysmLook);
		SchoolLooks.register(Form.ANEURYSM_RUPTURE, bloodAneurysmLook);
		SchoolLooks.register(Form.GROWTH, new VitalEffusionLook());
		var crimsonCoronationLook = new CrimsonCoronationLook();
		SchoolLooks.register(Form.CROWN, crimsonCoronationLook);
		SchoolLooks.register(Form.CROWN_CHARGE, crimsonCoronationLook);
		var crimsonTitheLook = new CrimsonTitheLook();
		SchoolLooks.register(Form.TITHE_CHAIN, crimsonTitheLook);
		SchoolLooks.register(Form.TITHE_VESSEL, crimsonTitheLook);
		SchoolLooks.register(Form.TITHE_RELEASE, crimsonTitheLook);
		SchoolLooks.register(Form.RUPTURE, new PressureLook());
		SchoolLooks.register(Form.ANIMUS_LOOK_1, new ExpansiveBloodCloudLook());
		SchoolLooks.register(Form.ANIMUS_LOOK_2, new PursuingBloodCloudLook());
		SchoolLooks.register(Form.ANIMUS_LOOK_3, new SanguineTempestLook());
		SchoolLooks.register(Form.ANIMUS_LOOK_4, new LivingBladeLook());
	}
}

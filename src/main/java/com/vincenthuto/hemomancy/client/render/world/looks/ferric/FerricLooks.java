package com.vincenthuto.hemomancy.client.render.world.looks.ferric;

import com.vincenthuto.hemomancy.client.render.world.looks.SchoolLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Ferric's manipulation looks (iron that rusts, scales and crusts dry), registered by form. A look for a
 * manipulation that shares another's cue today is held on one of the school's reserved forms and draws that cue's
 * old look until its sender moves.
 */
public final class FerricLooks {
	private FerricLooks() {}

	public static void register() {
		SchoolLooks.register(Form.NEEDLE_CHARGE, new BloodNeedleLook());
		SchoolLooks.register(Form.FAN_CHARGE, new BloodNeedleFanLook());
		SchoolLooks.register(Form.LANCE_CHARGE, new BloodNeedleLanceLook());
		SchoolLooks.register(Form.RETORT, new IronRetortLook());
		var ironRetortGuardLook = new IronRetortGuardLook();
		SchoolLooks.register(Form.RETORT_GUARD, ironRetortGuardLook);
		SchoolLooks.register(Form.RETORT_REPEL, ironRetortGuardLook);
		var ironheartedLook = new IronheartedLook();
		SchoolLooks.register(Form.IRON_HEART, ironheartedLook);
		SchoolLooks.register(Form.IRON_CHARGE, ironheartedLook);
		SchoolLooks.register(Form.MAGNET, new SanguineMagnetismLook());
		SchoolLooks.register(Form.IRON_FORK, new SanguineMagnetismRunLook());
		SchoolLooks.register(Form.FERRIC_RECOIL, new FerricRecoilLook());
		SchoolLooks.register(Form.CHOIR, new IronChoirLook());
		SchoolLooks.register(Form.LODESTONE_COLLAPSE, new LodestoneCollapseLook());
		SchoolLooks.register(Form.ORE, new VascularDowsingLook());
		SchoolLooks.register(Form.FERRIC_IMPACT, new LodeDrawLook());
		SchoolLooks.register(Form.LODESTONE_FIELD, new LivingAxeLook());
		SchoolLooks.register(Form.FERRIC_LOOK_1, new HematicHewingLook());
	}
}

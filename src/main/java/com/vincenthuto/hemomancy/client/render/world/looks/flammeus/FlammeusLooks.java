package com.vincenthuto.hemomancy.client.render.world.looks.flammeus;

import com.vincenthuto.hemomancy.client.render.world.looks.SchoolLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Flammeus's manipulation looks (blood that burns: crimson flame rising out of blood), registered by form. A look
 * for a manipulation that shares another's cue today is held on one of the school's reserved forms and draws that
 * cue's old look until its sender moves.
 */
public final class FlammeusLooks {
	private FlammeusLooks() {}

	public static void register() {
		SchoolLooks.register(Form.FLAME_CONJURE, new CrimsonFlameConjurationLook());
		SchoolLooks.register(Form.FLAME_PAINT_HELD, new FlamePaintLook());
		SchoolLooks.register(Form.FORGE, new PyreticForgeLook());
		SchoolLooks.register(Form.IGNITION, new SanguineIgnitionLook());
		var vitricCombustionLook = new VitricCombustionLook();
		SchoolLooks.register(Form.GLASS, vitricCombustionLook);
		SchoolLooks.register(Form.GLASS_CHARGE, vitricCombustionLook);
		var vitricSeedLook = new VitricSeedLook();
		SchoolLooks.register(Form.VITRIC_SEED, vitricSeedLook);
		SchoolLooks.register(Form.VITRIC_SEED_ANNEALED, vitricSeedLook);
		SchoolLooks.register(Form.VITRIC_SEED_BURST, vitricSeedLook);
		SchoolLooks.register(Form.CAUTERIZE, new CauterizingRebukeLook());
		var cauteryLook = new CauteryLook();
		SchoolLooks.register(Form.CAUTERY_GUARD, cauteryLook);
		SchoolLooks.register(Form.CAUTERY_DRINK, cauteryLook);
		SchoolLooks.register(Form.CAUTERY_VENT, cauteryLook);
		SchoolLooks.register(Form.UPDRAFT, new ScaldingUpdraftLook());
		var updraftMoveLook = new UpdraftMoveLook();
		SchoolLooks.register(Form.UPDRAFT_LAUNCH, updraftMoveLook);
		SchoolLooks.register(Form.UPDRAFT_HANG, updraftMoveLook);
		SchoolLooks.register(Form.UPDRAFT_SLAM, updraftMoveLook);
		SchoolLooks.register(Form.SEARING_LASH, new SearingLashLook());
		SchoolLooks.register(Form.FURNACE, new FurnaceVeinsLook());
		var phoenixDebtLook = new PhoenixDebtLook();
		SchoolLooks.register(Form.PHOENIX, phoenixDebtLook);
		SchoolLooks.register(Form.PHOENIX_READY, phoenixDebtLook);
		SchoolLooks.register(Form.FLAMMEUS_LOOK_1, new SoaringUpdraftLook());
		SchoolLooks.register(Form.FLAMMEUS_LOOK_2, new SuspendedUpdraftLook());
		SchoolLooks.register(Form.FLAMMEUS_LOOK_3, new ExpulsiveUpdraftLook());
	}
}

package com.vincenthuto.hemomancy.client.render.world.looks.ductilis;

import com.vincenthuto.hemomancy.client.render.world.looks.SchoolLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

/**
 * Ductilis's manipulation looks (nerve and live current), registered by form. A look for a manipulation that shares
 * another's cue today is held on one of the school's reserved forms and draws that cue's old look until its sender
 * moves.
 */
public final class DuctilisLooks {
	private DuctilisLooks() {}

	public static void register() {
		SchoolLooks.register(Form.NERVE_HIT, new SynapticJoltLook());
		SchoolLooks.register(Form.SYNAPTIC_WEB, new SynapticCurrentLook());
		SchoolLooks.register(Form.LIGHTNING_CHARGE, new ActivationPotentialLook());
		var sanguineMarionetteLook = new SanguineMarionetteLook();
		SchoolLooks.register(Form.MARIONETTE_TETHER, sanguineMarionetteLook);
		SchoolLooks.register(Form.MARIONETTE_ORDER, sanguineMarionetteLook);
		var deadlyGazeLook = new DeadlyGazeLook();
		SchoolLooks.register(Form.GAZE_CHARGE, deadlyGazeLook);
		SchoolLooks.register(Form.GAZE_GRIP, deadlyGazeLook);
		SchoolLooks.register(Form.GAZE_SLAM, deadlyGazeLook);
		SchoolLooks.register(Form.MARK, new ConductiveMarkLook());
		SchoolLooks.register(Form.NERVE_PULSE, new HemolymphalPulseLook());
		SchoolLooks.register(Form.SALTATORY_STEP, new SaltatoryConductionLook());
		SchoolLooks.register(Form.CIRCUIT, new LivingCircuitLook());
		var threadRipperLook = new ThreadRipperLook();
		SchoolLooks.register(Form.THREAD, threadRipperLook);
		SchoolLooks.register(Form.THREAD_CHARGE, threadRipperLook);
		var sovereignInstinctLook = new SovereignInstinctLook();
		SchoolLooks.register(Form.COMMAND, sovereignInstinctLook);
		SchoolLooks.register(Form.SOVEREIGN_LASH, sovereignInstinctLook);
		SchoolLooks.register(Form.PARALYSIS, new ParalysisLook());
		SchoolLooks.register(Form.DUCTILIS_LOOK_1, new SynapticArcLightLook());
		SchoolLooks.register(Form.DUCTILIS_LOOK_2, new SynapticStormLook());
		SchoolLooks.register(Form.DUCTILIS_LOOK_3, new LivingCrossbowLook());
	}
}

package com.vincenthuto.hemomancy.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Ductilis's moveset looks (blood moveset, stage 3): each new focal move is its own geometry class hooked in the one
 * manipulation pass ahead of the shared tiers (the Current's web rooted on the casting hand), the live beads collected in
 * the same pass, the Command's strings taking the Marionette tether only for a Command puppet, no class borrowing
 * another move's geometry or a vanilla particle, and the body behind the moves one claiming pose.
 */
class DuctilisMovesetVisualSourceTest {
	private static final String WORLD = "client/render/world/";
	private static final List<String> GEOMETRY = List.of("SaltatoryStepGeometry", "SynapticCurrentGeometry",
			"MarionetteTetherGeometry");
	/** Other moves' geometry the new classes must not borrow. */
	private static final List<String> NOT_REUSED = List.of("BloodGuardGeometry", "HematicRiposteGeometry",
			"ShadeStepGeometry", "BloodRushGeometry", "NerveCommandGeometry", "SanguineWardGeometry", "DeadlyGazeGeometry",
			"PuppetStringsGeometry", "BloodShotGeometry", "FerricDuctilisGeometry.draw(", "FerricDuctilisGeometry.ribbon(",
			"VisceralGeometry", "PuppeteerThreadEndpointRules");

	@Test
	void eachFocalMoveIsHookedAheadOfTheSharedTiers() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		int shared = renderer.indexOf("if(AnimusMortemGeometry.handles(packet.form())) {");
		assertTrue(shared > 0, "the shared Animus and Mortem tier moved; re-anchor this guardrail");
		for (String geometry : GEOMETRY) {
			int hook = renderer.indexOf(geometry + ".handles(");
			assertTrue(hook > 0 && hook < shared, geometry + " must be hooked before the shared tiers");
		}
		String anchored = SourceAssertions.methodBody(renderer, "static boolean bodyAnchored(");
		SourceAssertions.assertContains("bodyAnchored", anchored, "SynapticCurrentGeometry.handles(form)");
		SourceAssertions.assertContains("ManipulationVisualRenderer", renderer, "SynapticCurrentGeometry.collect(");
		SourceAssertions.assertContains("ManipulationVisualRenderer", renderer, "MarionetteTetherGeometry.puppet(");
	}

	@Test
	void noFocalMoveBorrowsAnotherMovesGeometry() {
		for (String geometry : GEOMETRY) {
			String source = SourceAssertions.readMainJava(WORLD + geometry + ".java");
			for (String other : NOT_REUSED) SourceAssertions.assertNotContains(geometry, source, other);
			SourceAssertions.assertNotContains(geometry, source, "ParticleTypes");
			SourceAssertions.assertNotContains(geometry, source, "Mth.smoothstep");
			SourceAssertions.assertNotContains(geometry, source, "RenderType.create");
			SourceAssertions.assertNotContains(geometry, source, "RenderLevelStageEvent");
		}
	}

	@Test
	void theCurrentsWebIsItsWholeLook() {
		String current = SourceAssertions.readMainJava("common/manipulation/ductilis/SynapticCurrentSculpting.java");
		SourceAssertions.assertNotContains("SynapticCurrentSculpting", current, "DuctilisLightningEffects.synapticJolt(");
		SourceAssertions.assertNotContains("SynapticCurrentSculpting", current, "DuctilisLightningEffects.conductiveArc(");
		SourceAssertions.assertContains("SynapticCurrentSculpting", current,
				"ManipulationVisuals.attached(player, ManipulationVisuals.Form.SYNAPTIC_WEB, 0.0D, 0, 0);");
	}

	@Test
	void theBodyBehindTheMovesIsOneClaimingPose() {
		String registry = SourceAssertions.readMainJava("client/player/PlayerAnimationRegistry.java");
		int ductilis = registry.indexOf("claims(\"ductilis_moveset\"");
		assertTrue(ductilis > 0 && ductilis < registry.indexOf("claims(\"strand_stroke\""),
				"Ductilis's poses claim the frame ahead of the strand stroke");
		SourceAssertions.assertContains("PlayerAnimationRegistry", registry, "DuctilisMovesetPlayerPose.apply(");
		SourceAssertions.assertContains("StaffGripPose", SourceAssertions.readMainJava("client/player/StaffGripPose.java"),
				"DuctilisMovesetPlayerPose.firstPerson(");
	}
}

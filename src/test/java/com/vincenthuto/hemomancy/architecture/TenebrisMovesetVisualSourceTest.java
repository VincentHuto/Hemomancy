package com.vincenthuto.hemomancy.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Tenebris's moveset looks (blood moveset, stage 3): the slip and the shade step are each their own geometry class, hooked
 * in the one manipulation pass ahead of the shared tiers and drawn on the Umbra material, the slip rooted on the body;
 * neither borrows another move's geometry (Umbral Reversal's tear stays Reversal's), a vanilla particle or a render type;
 * the Rend family's seam is drawn by Umbral Rend's own geometry; and the body behind the moves is one claiming pose ahead
 * of the plain guard's, with a first-person Staff hook.
 */
class TenebrisMovesetVisualSourceTest {
	private static final String WORLD = "client/render/world/";
	private static final List<String> GEOMETRY = List.of("VeilSlipGeometry", "ShadeStepGeometry");
	/** Other moves' geometry the new classes must not borrow. */
	private static final List<String> NOT_REUSED = List.of("UmbralTearGeometry", "UmbralRendGeometry", "LuxUmbraGeometry.draw(",
			"HematicRiposteGeometry", "BloodGuardGeometry", "BloodRushGeometry", "StrandSchoolGeometry", "AvatarManifestGeometry");

	@Test
	void bothFocalMovesAreHookedAheadOfTheSharedTiersOnTheUmbraMaterial() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		int shared = renderer.indexOf("if(AnimusMortemGeometry.handles(packet.form())) {");
		assertTrue(shared > 0, "the shared Animus and Mortem tier moved; re-anchor this guardrail");
		for (String geometry : GEOMETRY) {
			int hook = renderer.indexOf(geometry + ".handles(");
			assertTrue(hook > 0 && hook < shared, geometry + " must be hooked before the shared tiers");
			SourceAssertions.assertContains("ManipulationVisualRenderer", renderer,
					geometry + ".draw(packet,poses,FLOWS.vertices(LuxUmbraBatch.Material.UMBRA)");
		}
		String anchored = SourceAssertions.methodBody(renderer, "static boolean bodyAnchored(");
		SourceAssertions.assertContains("bodyAnchored", anchored, "VeilSlipGeometry.handles(form)");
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
	void theRendsSeamIsUmbralRendsOwnAttachedVariant() {
		String rend = SourceAssertions.readMainJava(WORLD + "UmbralRendGeometry.java");
		SourceAssertions.assertContains("UmbralRendGeometry", rend, "if (packet.entityId() >= 0) {");
		SourceAssertions.assertContains("UmbralRendGeometry", rend, "private static void stitch(");
	}

	@Test
	void theBodyBehindTheMovesIsOneClaimingPoseAheadOfThePlainGuard() {
		String registry = SourceAssertions.readMainJava("client/player/PlayerAnimationRegistry.java");
		int tenebris = registry.indexOf("claims(\"tenebris_moveset\"");
		assertTrue(tenebris > 0 && tenebris < registry.indexOf("claims(\"blood_guard\""),
				"the slip's dodge claims the frame ahead of the plain guard standing in");
		SourceAssertions.assertContains("PlayerAnimationRegistry", registry, "TenebrisMovesetPlayerPose.apply(");
		SourceAssertions.assertContains("StaffGripPose", SourceAssertions.readMainJava("client/player/StaffGripPose.java"),
				"TenebrisMovesetPlayerPose.firstPerson(");
	}
}

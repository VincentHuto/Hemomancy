package com.vincenthuto.hemomancy.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Animus's moveset looks (blood moveset, stage 3): each new focal move is its own geometry class, drawn in the one
 * manipulation pass of {@code WorldEffectDispatcher} (the heave's cue ahead of the shared Animus and Mortem tier; the
 * crest, the slab and the cloud's feed collected from their synced entities), none of them a reuse of another move's
 * geometry (the 2026-11-12 ruling against recolours), and the body behind them one claiming pose in both views.
 */
class AnimusMovesetVisualSourceTest {
	private static final String WORLD = "client/render/world/";
	private static final List<String> GEOMETRY = List.of("HematicTideGeometry", "HematicSlabGeometry",
			"BloodBindingHeaveGeometry", "BloodCloudCondenseGeometry");
	/** Other moves' geometry the new classes must not borrow. */
	private static final List<String> NOT_REUSED = List.of("BloodGuardGeometry", "HematicRiposteGeometry",
			"BloodBindingTendrilGeometry", "AnimusMortemGeometry.draw(", "LivingLandRenderer", "TendonLineRenderer",
			"SanguineTendrilRibbonRenderer", "BloodRushGeometry", "CellHandGeometry");

	@Test
	void eachFocalMoveIsDrawnInTheManipulationPass() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		int shared = renderer.indexOf("if(AnimusMortemGeometry.handles(packet.form())) {");
		assertTrue(shared > 0, "the shared Animus and Mortem tier moved; re-anchor this guardrail");
		int heave = renderer.indexOf("BloodBindingHeaveGeometry.handles(");
		assertTrue(heave > 0 && heave < shared, "the heave must be hooked before the shared tiers");
		for (String geometry : List.of("HematicTideGeometry", "HematicSlabGeometry", "BloodCloudCondenseGeometry"))
			SourceAssertions.assertContains("ManipulationVisualRenderer", renderer, geometry + ".collect(");
	}

	@Test
	void noFocalMoveBorrowsAnotherMovesGeometry() {
		for (String geometry : GEOMETRY) {
			String source = SourceAssertions.readMainJava(WORLD + geometry + ".java");
			for (String other : NOT_REUSED) SourceAssertions.assertNotContains(geometry, source, other);
			for (String sibling : GEOMETRY)
				if (!sibling.equals(geometry)) SourceAssertions.assertNotContains(geometry, source, sibling + ".");
			SourceAssertions.assertNotContains(geometry, source, "ParticleTypes");
			SourceAssertions.assertNotContains(geometry, source, "Mth.smoothstep");
		}
	}

	@Test
	void theBodyBehindTheMovesIsOneClaimingPose() {
		String registry = SourceAssertions.readMainJava("client/player/PlayerAnimationRegistry.java");
		int animus = registry.indexOf("claims(\"animus_moveset\"");
		int guard = registry.indexOf("claims(\"blood_guard\"");
		assertTrue(animus > 0 && animus < guard, "the Animus moveset pose claims ahead of the plain guard");
		String grip = SourceAssertions.readMainJava("client/player/StaffGripPose.java");
		SourceAssertions.assertContains("StaffGripPose", grip, "AnimusMovesetPlayerPose.firstPerson(");
	}
}

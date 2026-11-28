package com.vincenthuto.hemomancy.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Ferric's moveset looks (blood moveset, stage 3): each new focal move is its own geometry class hooked in the one
 * manipulation pass ahead of the shared tiers (the flick and the Retort's collar rooted on the body), the lodged needles
 * drawn in the school-state pass in place of the bare Lodestone mark, the pillar's ghost collected in the same pass, no
 * class borrowing another move's geometry or a vanilla particle, and the body behind the moves one claiming pose.
 */
class FerricMovesetVisualSourceTest {
	private static final String WORLD = "client/render/world/";
	private static final List<String> CUE_GEOMETRY = List.of("NeedleFlickGeometry", "IronRetortGuardGeometry",
			"FerricRecoilGeometry", "IronForkGeometry", "LodgedNeedleMarks");
	private static final List<String> GEOMETRY = List.of("NeedleFlickGeometry", "IronRetortGuardGeometry",
			"FerricRecoilGeometry", "IronForkGeometry", "LodgedNeedleMarks", "MagnetismPillarGhost");
	/** Other moves' geometry the new classes must not borrow. */
	private static final List<String> NOT_REUSED = List.of("BloodGuardGeometry", "HematicRiposteGeometry",
			"ForgedNeedleGeometry", "StrandSchoolGeometry", "LodestoneCollapseGeometry", "LodestoneFieldGeometry",
			"WeaponConjureGeometry", "BloodRushGeometry", "CellHandGeometry", "FerricDuctilisGeometry.draw(",
			"FerricDuctilisGeometry.construct(", "SchoolStateMarks.");

	@Test
	void eachFocalMoveIsHookedAheadOfTheSharedTiers() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		int shared = renderer.indexOf("if(AnimusMortemGeometry.handles(packet.form())) {");
		assertTrue(shared > 0, "the shared Animus and Mortem tier moved; re-anchor this guardrail");
		for (String geometry : CUE_GEOMETRY) {
			int hook = renderer.indexOf(geometry + ".handles(");
			assertTrue(hook > 0 && hook < shared, geometry + " must be hooked before the shared tiers");
		}
		String anchored = SourceAssertions.methodBody(renderer, "static boolean bodyAnchored(");
		SourceAssertions.assertContains("bodyAnchored", anchored, "NeedleFlickGeometry.handles(form)");
		SourceAssertions.assertContains("bodyAnchored", anchored, "IronRetortGuardGeometry.anchored(form)");
		SourceAssertions.assertContains("ManipulationVisualRenderer", renderer, "MagnetismPillarGhost.collect(");
	}

	@Test
	void lodgedNeedlesReplaceTheBareLodestoneMark() {
		String visuals = SourceAssertions.readMainJava(WORLD + "SchoolStateVisuals.java");
		SourceAssertions.assertContains("SchoolStateVisuals", visuals, "LodgedNeedleMarks.draw(");
		SourceAssertions.assertContains("SchoolStateVisuals", visuals, "LodgedNeedles.count(living)");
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
	void theBodyBehindTheMovesIsOneClaimingPose() {
		String registry = SourceAssertions.readMainJava("client/player/PlayerAnimationRegistry.java");
		int ferric = registry.indexOf("claims(\"ferric_moveset\"");
		assertTrue(ferric > 0 && ferric < registry.indexOf("claims(\"strand_stroke\""),
				"Ferric's poses claim the frame ahead of the strand stroke");
		SourceAssertions.assertContains("PlayerAnimationRegistry", registry, "FerricMovesetPlayerPose.apply(");
	}
}

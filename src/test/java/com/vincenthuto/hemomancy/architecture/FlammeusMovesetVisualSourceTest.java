package com.vincenthuto.hemomancy.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Flammeus's moveset looks (blood moveset, stage 3): each new focal move is its own geometry class, hooked into
 * {@code ManipulationVisualRenderer} ahead of the shared tiers, the two attached forms drawn from the wearer's pose, and
 * none of them a reuse of another move's geometry (the 2026-11-12 ruling against recolours). The sear is its own accent
 * in the strand's Flammeus dress, no longer the tap's stand-in.
 */
class FlammeusMovesetVisualSourceTest {
	private static final String WORLD = "client/render/world/";
	private static final List<String> GEOMETRY = List.of("CauteryGuardGeometry", "VitricSeedGeometry", "UpdraftLaunchGeometry");
	/** Other moves' geometry the new classes must not borrow. */
	private static final List<String> NOT_REUSED = List.of("BloodGuardGeometry", "SearingLashGeometry", "PhoenixDebtGeometry",
			"LivingTorchFlames", "LivingTorchBreathEffects", "WakeGlideGeometry", "RadiantWakeGeometry", "HematicRiposteGeometry",
			"ThermalGeometry.draw(", "case UPDRAFT", "Form.UPDRAFT,");

	@Test
	void eachFocalMoveIsHookedAheadOfTheSharedTiers() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		int shared = renderer.indexOf("if(AnimusMortemGeometry.handles(packet.form())) {");
		assertTrue(shared > 0, "the shared Animus and Mortem tier moved; re-anchor this guardrail");
		for (String geometry : List.of("VitricSeedGeometry", "UpdraftLaunchGeometry", "CauteryGuardGeometry")) {
			int hook = renderer.indexOf(geometry + ".handles(");
			assertTrue(hook > 0 && hook < shared, geometry + " must be hooked before the shared tiers");
		}
	}

	@Test
	void theAttachedFormsAreDrawnFromTheWearersPose() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		String anchored = SourceAssertions.methodBody(renderer, "static boolean bodyAnchored(");
		SourceAssertions.assertContains("bodyAnchored", anchored, "CauteryGuardGeometry.anchored(form)");
		SourceAssertions.assertContains("bodyAnchored", anchored, "UpdraftLaunchGeometry.anchored(form)");
	}

	@Test
	void noFocalMoveBorrowsAnotherMovesGeometry() {
		for (String geometry : GEOMETRY) {
			String source = SourceAssertions.readMainJava(WORLD + geometry + ".java");
			for (String other : NOT_REUSED) SourceAssertions.assertNotContains(geometry, source, other);
			for (String sibling : GEOMETRY)
				if (!sibling.equals(geometry)) SourceAssertions.assertNotContains(geometry, source, sibling);
			SourceAssertions.assertNotContains(geometry, source, "ParticleTypes");
		}
	}

	@Test
	void theSearIsItsOwnAccentInTheFlammeusDress() {
		String strands = SourceAssertions.readMainJava(WORLD + "StrandRenderer.java");
		SourceAssertions.assertContains("StrandRenderer", strands, "case SEAR -> sear(");
		SourceAssertions.assertNotContains("StrandRenderer", strands, "case TAP, SEAR");
	}
}

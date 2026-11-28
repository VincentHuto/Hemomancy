package com.vincenthuto.hemomancy.architecture;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Lux's looks (blood moveset, stage 3) keep the visual standard: each new focal move has its own geometry class, hooked
 * into the world pass ahead of the shared branches and drawn on the school's Lux material, with no vanilla particle, no
 * ring and no render type of its own; the pane is drawn in its own plane, never as a camera-facing card; and the pane's
 * and the glide's poses sit in the third-person order beside the other school moves'.
 */
final class LuxLooksGuardrailTest {
	private static final String WORLD = "client/render/world/";
	private static final List<String> GEOMETRY = List.of("FlareGlintGeometry", "SpecularPaneGeometry", "WakeGlideGeometry",
			"FlareRevealGeometry", "FlarePrimedBeamGeometry");

	@Test
	void eachLookIsHookedAheadOfTheSharedBranches() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		int shared = renderer.indexOf("if(AnimusMortemGeometry.handles(packet.form()))");
		assertTrue(shared > 0, "the shared Animus and Mortem branch is where the renderer says it is");
		for (String geometry : List.of("FlareGlintGeometry", "SpecularPaneGeometry", "WakeGlideGeometry")) {
			int hook = renderer.indexOf(geometry + ".");
			assertTrue(hook > 0 && hook < shared, geometry + " is hooked before the shared branch");
		}
		assertContains("the pane's cues reach its pose's state", renderer, "SpecularPaneClientState.accept(");
		assertContains("the primed beam is drawn over the searchlight",
				SourceAssertions.readMainJava(WORLD + "StrandRenderer.java"), "FlarePrimedBeamGeometry.draw(");
		assertContains("the Reveal's line is drawn as a line", SourceAssertions.readMainJava(WORLD + "LuxUmbraGeometry.java"),
				"FlareRevealGeometry.line(packet)");
	}

	@Test
	void eachLookDrawsOnTheLuxMaterialWithNoVanillaParticleAndNoRing() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		assertContains("the school's Lux material", renderer, "LuxUmbraBatch.Material.LUX");
		for (String geometry : GEOMETRY) {
			String source = SourceAssertions.readMainJava(WORLD + geometry + ".java");
			assertNotContains(geometry + " draws no vanilla particle", source, "ParticleTypes");
			assertNotContains(geometry + " draws no ring", source, "RIPPLE");
			assertNotContains(geometry + " builds no render type of its own", source, "RenderType");
		}
	}

	@Test
	void thePaneIsAMirrorInItsOwnPlane() {
		String pane = SourceAssertions.readMainJava(WORLD + "SpecularPaneGeometry.java");
		assertContains("the membrane is laid on the pane's own axes", pane, "MaterialQuads.quad(");
		assertContains("the pane's plane is the mechanics' own", pane, "SpecularPaneRules.Pane.of(");
	}

	@Test
	void thePaneAndTheGlidePoseBesideTheOtherSchoolMoves() {
		String registry = SourceAssertions.readMainJava("client/player/PlayerAnimationRegistry.java");
		int cautery = registry.indexOf("claims(\"cautery_guard\"");
		int pane = registry.indexOf("claims(\"specular_pane\"");
		int updraft = registry.indexOf("claims(\"updraft\"");
		int glide = registry.indexOf("claims(\"wake_glide\"");
		assertTrue(cautery > 0 && pane > cautery && updraft > pane, "the pane poses after Cautery, before the Updraft");
		assertTrue(glide > updraft, "the glide poses after the Updraft");
	}
}

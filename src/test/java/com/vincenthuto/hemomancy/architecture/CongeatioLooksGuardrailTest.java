package com.vincenthuto.hemomancy.architecture;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Congeatio's looks (blood moveset, stage 3) keep the visual standard: each new focal move has its own geometry class,
 * hooked into the world pass ahead of the shared branches, drawn on the school's cruor and rime materials, with no
 * vanilla particle and no ring; the flurry and the course draw no {@code CRUOR_BREAK} (the spars are the Bloom's); and
 * the slide pose sits after Venous Cling in the third-person order.
 */
final class CongeatioLooksGuardrailTest {
	private static final String WORLD = "client/render/world/";
	private static final List<String> GEOMETRY = List.of("RimeFlurryGeometry", "GlacialCourseGeometry", "CrystallineBloomGeometry");

	@Test
	void eachLookIsHookedAheadOfTheSharedBranches() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		int shared = renderer.indexOf("if(AnimusMortemGeometry.handles(packet.form()))");
		assertTrue(shared > 0, "the shared Animus and Mortem branch is where the renderer says it is");
		for (String geometry : GEOMETRY) {
			int hook = renderer.indexOf(geometry + ".handles(");
			assertTrue(hook > 0 && hook < shared, geometry + " is hooked before the shared branch");
		}
		assertContains("the flurry in flight is drawn from its entity in the flow pass", renderer, "RimeFlurryGeometry.collect(");
		assertContains("the course is drawn from the caster's own pose", renderer, "GlacialCourseGeometry.handles(form)");
		assertContains("the course's cues reach the slide pose's state", renderer, "GlacialCourseClientState.accept(");
	}

	@Test
	void eachLookDrawsOnTheSchoolsMaterialsWithNoVanillaParticleAndNoRing() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		assertContains("the school's cruor material", renderer, "LuxUmbraBatch.Material.CRUOR");
		assertContains("the school's rime material", renderer, "LuxUmbraBatch.Material.RIME");
		for (String geometry : GEOMETRY) {
			String source = SourceAssertions.readMainJava(WORLD + geometry + ".java");
			assertNotContains(geometry + " draws no vanilla particle", source, "ParticleTypes");
			assertNotContains(geometry + " draws no ring", source, "RIPPLE");
			assertNotContains(geometry + " builds no render type of its own", source, "RenderType");
		}
		for (String geometry : List.of("RimeFlurryGeometry", "GlacialCourseGeometry"))
			assertNotContains(geometry + " shatters nothing: the spars are the Bloom's", SourceAssertions.readMainJava(WORLD + geometry + ".java"),
					"CRUOR_BREAK");
	}

	@Test
	void theSlidePoseFollowsVenousCling() {
		String registry = SourceAssertions.readMainJava("client/player/PlayerAnimationRegistry.java");
		int cling = registry.indexOf("claims(\"venous_cling\"");
		int course = registry.indexOf("claims(\"glacial_course\"");
		assertTrue(cling > 0 && course > cling, "the Glacial Course's slide pose sits after Venous Cling");
	}
}

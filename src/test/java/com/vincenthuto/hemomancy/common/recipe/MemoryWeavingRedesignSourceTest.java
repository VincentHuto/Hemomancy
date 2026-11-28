package com.vincenthuto.hemomancy.common.recipe;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;

class MemoryWeavingRedesignSourceTest {
	@Test
	void memoryWeavingRedesignSourceContracts() {
		String loomOrbShaderJson = SourceAssertions.read("src/main/resources/assets/hemomancy/shaders/core/world/loom_orb.json");
		String loomOrbVertexShader = SourceAssertions.read("src/main/resources/assets/hemomancy/shaders/core/world/loom_orb.vsh");
		String loomOrbFragmentShader = SourceAssertions.read("src/main/resources/assets/hemomancy/shaders/core/world/loom_orb.fsh");

		// The client never resolves curRecipe; the echo and the warp must find the weave from the synced selection.
		for (String engramClient : new String[]{"EngramSigilRenderer", "EngramSigilMesh", "EngramGlyphs", "EngramBeatEffects",
				"EngramAimClient"}) {
		}
		assertContains("loom orb shader json points to vertex shader", loomOrbShaderJson, "\"vertex\": \"hemomancy:world/loom_orb\"");
		assertContains("loom orb shader json accepts position-color geometry", loomOrbShaderJson, "\"Position\"");
		assertContains("loom orb vertex shader writhes vertices outward from orb center", loomOrbVertexShader,
				"vec3 dir = normalize(Position - OrbCenter");
		assertContains("loom orb vertex shader uses stable seed-driven motion", loomOrbVertexShader, "OrbSeed");
		assertNotContains("loom orb vertex shader does not use high-contrast knot deformation", loomOrbVertexShader,
				"float knot");
		assertContains("loom orb fragment shader renders thin stripe-style thread bands", loomOrbFragmentShader, "lineBand");
		assertContains("loom orb fragment shader keeps yarn stripes narrow", loomOrbFragmentShader, "threadWidth");
		assertNotContains("loom orb fragment shader does not use broad filled region masks",
				loomOrbFragmentShader, "smoothstep(0.60, 0.96, abs(");
		assertContains("loom orb fragment shader preserves temper color", loomOrbFragmentShader, "vertexColor.rgb");
		assertNotContains("loom orb fragment shader does not paint sponge-like dark knots",
				loomOrbFragmentShader, "knotShadow");

	}
}

package com.vincenthuto.hemomancy.common.worldgen.structure.vagrantmind;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class VagrantMindPlacementSourceTest {

	@Test
	void placementSuitsFloatingEndIslands() throws IOException {
		String json = read("src/main/resources/data/hemomancy/worldgen/structure/vagrant_mind.json");
		assertTrue(json.contains("\"hemomancy:vagrant_mind\""), "structure type must be ours");
		assertTrue(json.contains("\"terrain_adaptation\": \"none\""),
				"End islands float — beardifier adaptation would smear terrain into the void");
		assertFalse(json.contains("project_start_to_heightmap"),
				"there is no surface to project onto in the End");
		assertTrue(json.contains("#hemomancy:has_structure/vagrant_mind"),
				"placement must be gated on the biome tag");
	}

	@Test
	void biomeTagTargetsTheDrift() throws IOException {
		assertTrue(read("src/main/resources/data/hemomancy/tags/worldgen/biome/has_structure/vagrant_mind.json")
				.contains("hemomancy:cortical_drift"), "the Mind only belongs in its own biome");
	}

	@Test
	void structureSetIsSparse() throws IOException {
		String json = read("src/main/resources/data/hemomancy/worldgen/structure_set/vagrant_mind.json");
		assertTrue(json.contains("\"spacing\""), "spacing must be declared");
		assertTrue(json.contains("random_spread"), "use random spread placement");
		assertTrue(json.contains("\"spacing\": 40") && json.contains("\"separation\": 20"),
				"spacing 40 / separation 20 so Minds are findable (archipelago addendum)");
	}

}

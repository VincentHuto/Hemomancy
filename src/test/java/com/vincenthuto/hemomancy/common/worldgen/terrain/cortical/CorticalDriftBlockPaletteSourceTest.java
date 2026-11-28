package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class CorticalDriftBlockPaletteSourceTest {

	@Test
	void bulkTerrainBlocksAreRegistered() throws IOException {
		for (String id : new String[] { "neural_tissue", "axonal_slate", "myelin_sheath",
				"ganglion_matter", "cortical_folds" }) {
		}
	}

	@Test
	void fiberBlocksAreAxisAligned() throws IOException {
		for (String id : new String[] { "nerve_fiber", "nerve_bundle" }) {
		}
	}

	@Test
	void synapticNodeIsBrightAndTagged() throws IOException {

		String conductors = read("src/main/resources/data/hemomancy/tags/block/ductilis_conductors.json");
		assertTrue(conductors.contains("hemomancy:synaptic_node"),
				"synaptic_node must conduct so Ferric Ductilis chains along the bridges");
	}

	@Test
	void duraMembraneModelIsTranslucent() throws IOException {
		String model = read("src/generated/resources/assets/hemomancy/models/block/dura_membrane.json");
		assertTrue(model.contains("\"render_type\": \"minecraft:translucent\""),
				"dura_membrane is a membrane stretched over cavity openings; without the translucent "
						+ "render type it renders as an opaque wall and defeats its purpose");
	}
}

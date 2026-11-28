package com.vincenthuto.hemomancy.common.block;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

/** Waterloggable decorative blocks keep one model set: water never picks a model. */
public final class WaterloggableDecorativeBlocksTest {
	private static final Path BLOCKSTATES = Path.of("src/main/resources/assets/hemomancy/blockstates");
	private static final List<String> TARGETS = List.of("suspended_blood_crystal", "suspended_cleansed_blood_crystal",
			"suspended_vivianite", "blood_echo_inscription", "rite_fragment_inscription", "specimen_jar", "blood_crystal",
			"pale_silver_bells", "iron_brazier", "sanguine_conduit", "mycelial_lantern", "morphling_cradle",
			"mortal_display", "dictation_table", "mnemonic_reliquary", "ghastly_alembic", "pallid_retort", "gourd",
			"scar_station", "morphling_incubator", "mycelial_crucible", "fungal_implantation_pylon", "vial_centrifuge",
			"scrying_podium", "scarlet_vanity", "unstained_podium", "semi_sentient_construct", "altar_of_cleansing",
			"sanguine_monolith", "filler_block", "somatic_loom", "puppeteers_spindle", "fungal_podium", "covenant_throne",
			"saint_sarcophagus", "dendritic_distributor");

	private WaterloggableDecorativeBlocksTest() {
	}

	@Test
	void blockstatesIgnoreWaterlogging() throws IOException {
		for (String id : TARGETS) {
			assertWaterIndependentModels(id, read(BLOCKSTATES.resolve(id + ".json")));
		}
	}

	static void assertWaterIndependentModels(String label, String source) {
		var blockstate = com.google.gson.JsonParser.parseString(source).getAsJsonObject();
		if (blockstate.has("multipart") == blockstate.has("variants")) {
			throw new AssertionError(label + ": expected one multipart or variants model definition");
		}
		assertNotContains(label + " should not enumerate waterlogged variants", source, "waterlogged=");
		assertNotContains(label + " should not select multipart models by waterlogging", source, "\"waterlogged\"");
	}
}

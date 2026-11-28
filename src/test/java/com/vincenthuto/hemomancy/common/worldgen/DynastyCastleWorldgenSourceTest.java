package com.vincenthuto.hemomancy.common.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DynastyCastleWorldgenSourceTest {

	private static final Path STRUCTURE = Path.of("src/main/resources/data/hemomancy/worldgen/structure/dynasty_castle.json");
	private static final Path SET = Path.of("src/main/resources/data/hemomancy/worldgen/structure_set/dynasty_castle.json");
	private static final Path BIOME_TAG = Path.of("src/main/resources/data/hemomancy/tags/worldgen/biome/has_structure/dynasty_castle.json");

	@Test
	void structureIsRegisteredAndSpaced() throws Exception {
		assertTrue(Files.readString(STRUCTURE).contains("hemomancy:dynasty_castle"));
		assertTrue(Files.readString(STRUCTURE).contains("beard_thin"));
		String set = Files.readString(SET);
		assertTrue(set.contains("random_spread"));
		assertTrue(set.contains("\"separation\""));
		String biomes = Files.readString(BIOME_TAG);
		assertTrue(biomes.contains("hemomancy:mycelial_meadows"));
		// fungal_gardens is the Overworld swamp/jungle replacement; castles belong to the dimension.
		assertFalse(biomes.contains("hemomancy:fungal_gardens"));
	}

}

package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class CorticalDriftBiomeRegistrationSourceTest {

	@Test
	void biomeJsonExists() throws IOException {
		Path biomeJson = Path.of("").toAbsolutePath()
				.resolve("src/main/resources/data/hemomancy/worldgen/biome/cortical_drift.json");
		assertTrue(Files.exists(biomeJson),
				"bootstrapBiomes is dead code in this repo - without this JSON file, "
						+ "hemomancy:cortical_drift does not exist at runtime no matter what BiomeInit says");

		JsonObject biome;
		try (var reader = Files.newBufferedReader(biomeJson)) {
			biome = JsonParser.parseReader(reader).getAsJsonObject();
		}

		var monsters = biome.getAsJsonObject("spawners").getAsJsonArray("monster");
		assertEquals(1, monsters.size(), "the Cortical Drift should only configure its cable-native monster");
		assertEquals("hemomancy:myelin_borer", monsters.get(0).getAsJsonObject().get("type").getAsString(),
				"the biome JSON's only monster spawner should be the Myelin Borer");
		assertFalse(monsters.toString().contains("hemomancy:abhorrent_thought"),
				"Abhorrent Thought must not spawn in Cortical Drift");

		assertFalse(biome.get("has_precipitation").getAsBoolean(),
				"cortical_drift must have has_precipitation=false in the JSON, matching the "
						+ "corticalDrift() builder's hasPrecipitation(false) - the builder is dead code so "
						+ "only the JSON value actually applies at runtime");
	}
}

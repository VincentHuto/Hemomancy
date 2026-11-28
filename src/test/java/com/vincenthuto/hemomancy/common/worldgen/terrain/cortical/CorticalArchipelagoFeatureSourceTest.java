package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class CorticalArchipelagoFeatureSourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();

	@Test
	void placedFeatureHasNoBiomeFilter() throws IOException {
		String placed = read("src/main/resources/data/hemomancy/worldgen/placed_feature/cortical_archipelago.json");
		assertTrue(placed.contains("hemomancy:cortical_archipelago"));
		assertFalse(placed.contains("minecraft:biome"),
				"chunks at patch edges must still draw islands the filter already validated");
	}

	@Test
	void archipelagoRunsOnceInEveryEndChunk() throws IOException {
		JsonObject modifier = JsonParser.parseString(read(
				"src/main/resources/data/hemomancy/neoforge/biome_modifier/add_cortical_archipelago.json"))
				.getAsJsonObject();
		assertEquals("neoforge:add_features", modifier.get("type").getAsString());
		assertEquals("#minecraft:is_end", modifier.get("biomes").getAsString(),
				"every End chunk must invoke the feature so cross-biome islands and cables cannot be sliced");
		assertEquals("hemomancy:cortical_archipelago", modifier.get("features").getAsString());
		assertEquals("surface_structures", modifier.get("step").getAsString());

		JsonObject endTag = JsonParser.parseString(
				read("src/main/resources/data/minecraft/tags/worldgen/biome/is_end.json")).getAsJsonObject();
		assertTrue(endTag.getAsJsonArray("values").asList().stream()
				.anyMatch(value -> value.getAsString().equals("hemomancy:cortical_drift")),
				"the custom biome must join minecraft:is_end so its own chunks receive the global feature");

		JsonObject biome = JsonParser.parseString(
				read("src/main/resources/data/hemomancy/worldgen/biome/cortical_drift.json")).getAsJsonObject();
		for (var step : biome.getAsJsonArray("features")) {
			assertFalse(step.getAsJsonArray().asList().stream()
					.anyMatch(value -> value.getAsString().equals("hemomancy:cortical_archipelago")),
					"direct biome registration would run the same archipelago twice in Cortical Drift chunks");
		}
	}

	@Test
	void nerveBridgeIsGoneFromMain() throws IOException {
		try (Stream<Path> files = Files.walk(ROOT.resolve("src/main"))) {
			for (Path file : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
				String name = file.getFileName().toString();
				assertFalse(name.toLowerCase().contains("nerve_bridge") || name.contains("NerveBridge"), file.toString());
			}
		}
	}

}

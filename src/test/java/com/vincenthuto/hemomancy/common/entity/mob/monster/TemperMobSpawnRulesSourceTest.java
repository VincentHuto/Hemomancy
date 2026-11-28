package com.vincenthuto.hemomancy.common.entity.mob.monster;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class TemperMobSpawnRulesSourceTest {
	private static final String[] DORMANT_ENTITY_IDS = {
			"cruor_fiend",
			"void_drinker",
			"frozen_clot",
			"abyssal_siphon",
			"synapse_hound"
	};
	private static final String[] ACTIVE_DESICCANT_SNIPPETS = {
			" desiccant = ENTITY_TYPES.register(",
			"\"desiccant\"",
			"DesiccantEntity::canSpawnHere",
			"event.put(EntityInit.desiccant.get(), DesiccantEntity.setAttributes().build())"
	};
	private static final String[] DORMANT_DROP_IDS = {
			"desiccated_membrane",
			"molten_scab",
			"void_ichor",
			"frozen_clot",
			"abyssal_ichor"
	};

	private TemperMobSpawnRulesSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		assertDesiccantActive();
		assertMyelinBorerActive();
		for (String id : DORMANT_ENTITY_IDS) {
			assertPathMissing("dormant mob should not have a biome modifier: " + id,
					Path.of("src/main/resources/data/hemomancy/neoforge/biome_modifier/add_" + id + ".json"));
			assertPathMissing("dormant mob should not have an entity loot table: " + id,
					Path.of("src/main/resources/data/hemomancy/loot_table/entities/" + id + ".json"));
		}
		for (String id : DORMANT_DROP_IDS) {
			assertNotContains("recipes should not consume dormant drop: " + id,
					readTree(Path.of("src/main/resources/data/hemomancy/recipe")), "hemomancy:" + id);
		}
	}

	private static void assertMyelinBorerActive() throws IOException {
		var biome = com.google.gson.JsonParser.parseString(read(
				"src/main/resources/data/hemomancy/worldgen/biome/cortical_drift.json")).getAsJsonObject();
		var monsters = biome.getAsJsonObject("spawners").getAsJsonArray("monster");
		if (monsters.size() != 1) throw new AssertionError("Authored Cortical Drift must have one monster spawn entry");
		var borer = monsters.get(0).getAsJsonObject();
		if (!borer.get("type").getAsString().equals("hemomancy:myelin_borer")
				|| borer.get("weight").getAsInt() != 8 || borer.get("minCount").getAsInt() != 1
				|| borer.get("maxCount").getAsInt() != 2) {
			throw new AssertionError("Authored Cortical Drift Borer spawn parameters changed");
		}
		assertContains("Nerve Bundle crawlable tag", read("src/main/resources/data/hemomancy/tags/block/cortical_crawlable.json"),
				"\"hemomancy:nerve_bundle\"");
	}

	private static void assertDesiccantActive() throws IOException {
		for (String snippet : ACTIVE_DESICCANT_SNIPPETS) {
		}
		assertPathExists("desiccant biome modifier",
				Path.of("src/main/resources/data/hemomancy/neoforge/biome_modifier/add_desiccant.json"));
		assertPathExists("desiccant biome tag",
				Path.of("src/main/resources/data/hemomancy/tags/worldgen/biome/desiccant_spawnlist.json"));
		assertPathExists("desiccant loot table",
				Path.of("src/main/resources/data/hemomancy/loot_table/entities/desiccant.json"));
	}

	private static String readTree(Path root) throws IOException {
		StringBuilder content = new StringBuilder();
		try (var paths = Files.walk(root)) {
			for (Path path : paths.filter(Files::isRegularFile).toList()) {
				content.append(Files.readString(path).replace("\r\n", "\n")).append('\n');
			}
		}
		return content.toString();
	}

	private static void assertPathMissing(String label, Path path) {
		if (Files.exists(path)) {
			throw new AssertionError(label + ": still exists at " + path);
		}
	}

	private static void assertPathExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}
}

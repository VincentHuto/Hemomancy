package com.vincenthuto.hemomancy.common.entity.mob.animal;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class VerdigrisMothResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private VerdigrisMothResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String spawnModifier = readResource("data/hemomancy/neoforge/biome_modifier/add_verdigris_moth.json");
		String spawnTag = readResource("data/hemomancy/tags/worldgen/biome/verdigris_moth_spawnlist.json");
		String lootTable = readResource("data/hemomancy/loot_table/entities/verdigris_moth.json");
		String lang = readResource("assets/hemomancy/lang/en_us.json");

		assertContains("spawn modifier type", spawnModifier, "\"type\": \"neoforge:add_spawns\"");
		assertContains("spawn modifier entity", spawnModifier, "\"type\": \"hemomancy:verdigris_moth\"");
		assertContains("forest spawn biome", spawnTag, "\"minecraft:forest\"");
		assertContains("dark forest spawn biome", spawnTag, "\"minecraft:dark_forest\"");
		assertContains("cold spawn biome", spawnTag, "\"minecraft:snowy_taiga\"");
		assertContains("mountain cold spawn biome", spawnTag, "\"minecraft:grove\"");

		assertContains("empty entity loot table", lootTable, "\"pools\": []");
		assertNotContains("death loot should not be a good Virid Salis source", lootTable,
				"hemomancy:virid_salis_trail");
		assertContains("entity translation", lang, "\"entity.hemomancy.verdigris_moth\": \"Verdigris Moth\"");
		assertContains("spawn egg translation", lang,
				"\"item.hemomancy.spawn_egg_verdigris_moth\": \"Verdigris Moth Spawn Egg\"");
		assertExists("verdigris moth texture",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/entity/verdigris_moth/model_verdigris_moth.png"));
	}

	private static String readResource(String path) throws IOException {
		return read(RESOURCE_ROOT.resolve(path));
	}

	private static void assertExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}
}

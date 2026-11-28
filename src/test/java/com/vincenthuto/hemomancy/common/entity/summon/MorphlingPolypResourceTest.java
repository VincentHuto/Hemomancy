package com.vincenthuto.hemomancy.common.entity.summon;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class MorphlingPolypResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");
	private static final Path DOC_ROOT = Path.of("docs");

	private MorphlingPolypResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		assertExists("appendage texture", RESOURCE_ROOT.resolve(
				"assets/hemomancy/textures/entity/morphling_polyp/model_morphling_polyp_layers.png"));
		assertExists("polyp spawn biome modifier", RESOURCE_ROOT.resolve(
				"data/hemomancy/neoforge/biome_modifier/add_morphling_polyp.json"));
		assertExists("polyp spawn biome tag", RESOURCE_ROOT.resolve(
				"data/hemomancy/tags/worldgen/biome/morphling_polyp_spawnlist.json"));

		String spawnModifier = readResource("data/hemomancy/neoforge/biome_modifier/add_morphling_polyp.json");
		assertContains("spawn modifier uses polyp", spawnModifier, "\"type\": \"hemomancy:morphling_polyp\"");
		assertContains("spawn modifier is rare", spawnModifier, "\"weight\": 3");

		String spawnTag = readResource("data/hemomancy/tags/worldgen/biome/morphling_polyp_spawnlist.json");
		assertContains("spawn tag includes plains", spawnTag, "\"minecraft:plains\"");
		assertContains("spawn tag includes desert", spawnTag, "\"minecraft:desert\"");
		assertContains("spawn tag includes ocean", spawnTag, "\"minecraft:ocean\"");
		assertContains("spawn tag includes lush caves", spawnTag, "\"minecraft:lush_caves\"");

		String lootTable = readResource("data/hemomancy/loot_table/entities/morphling_polyp.json");
		assertContains("loot table drops polyp item", lootTable, "\"name\": \"hemomancy:morphling_polyp\"");
		assertNotContains("loot table no longer uses spore sac as main drop", lootTable, "hemomancy:spore_sac");

		String language = readResource("assets/hemomancy/lang/en_us.json");
		assertContains("entity translation remains", language, "\"entity.hemomancy.morphling_polyp\": \"Morphling Polyp\"");

		String reference = read(DOC_ROOT.resolve("HEMOMANCY_REFERENCE.md"));
		assertContains("reference documents layered wild polyps", reference, "layered wild polyps");
		assertContains("reference documents first polyp source", reference, "first Morphling Polyp");
	}

	private static String readResource(String relativePath) throws IOException {
		return read(RESOURCE_ROOT.resolve(relativePath));
	}

	private static void assertExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}
}

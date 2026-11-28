package com.vincenthuto.hemomancy.common.entity.mob.animal;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class CrimsonDoeVenousStriderResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private CrimsonDoeVenousStriderResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {

		String crimsonModifier = readResource("data/hemomancy/neoforge/biome_modifier/add_crimson_doe.json");
		String crimsonTag = readResource("data/hemomancy/tags/worldgen/biome/crimson_doe_spawnlist.json");
		assertContains("crimson doe modifier type", crimsonModifier, "\"type\": \"neoforge:add_spawns\"");
		assertContains("crimson doe modifier entity", crimsonModifier, "\"type\": \"hemomancy:crimson_doe\"");
		assertContains("crimson doe plains spawn", crimsonTag, "\"minecraft:plains\"");
		assertContains("crimson doe meadow spawn", crimsonTag, "\"minecraft:meadow\"");
		assertContains("crimson doe fungal garden spawn", crimsonTag, "\"hemomancy:fungal_gardens\"");

		String striderModifier = readResource("data/hemomancy/neoforge/biome_modifier/add_venous_strider.json");
		String striderTag = readResource("data/hemomancy/tags/worldgen/biome/venous_strider_spawnlist.json");
		String hemorrhagicPlateau = readResource("data/hemomancy/worldgen/biome/hemorrhagic_plateau.json");
		String striderLoot = readResource("data/hemomancy/loot_table/entities/venous_strider.json");
		String sabatonsRecipe = readResource("data/hemomancy/recipe/venous_strider_sabatons.json");
		String lang = readResource("assets/hemomancy/lang/en_us.json");
		String pinionModel = readResource("assets/hemomancy/models/item/venous_pinion.json");
		assertContains("venous strider modifier type", striderModifier, "\"type\": \"neoforge:add_spawns\"");
		assertContains("venous strider modifier entity", striderModifier, "\"type\": \"hemomancy:venous_strider\"");
		assertContains("venous strider mushroom spawn", striderTag, "\"minecraft:mushroom_fields\"");
		assertContains("venous strider swamp spawn", striderTag, "\"minecraft:mangrove_swamp\"");
		assertContains("venous strider fungal garden spawn", striderTag, "\"hemomancy:fungal_gardens\"");
		assertContains("venous strider fungal isles spawn", striderTag, "\"hemomancy:fungal_isles\"");
		assertContains("venous strider hemorrhagic plateau spawn", hemorrhagicPlateau,
				"\"type\": \"hemomancy:venous_strider\"");
		assertContains("venous pinion loot", striderLoot, "\"name\": \"hemomancy:venous_pinion\"");
		assertContains("sabatons recipe uses venous pinion", sabatonsRecipe, "\"item\": \"hemomancy:venous_pinion\"");
		assertNotContains("sabatons recipe no longer consumes chalybeate sclerite", sabatonsRecipe,
				"\"item\": \"hemomancy:chalybeate_sclerite\"");
		assertContains("venous pinion lang", lang, "\"item.hemomancy.venous_pinion\": \"Venous Pinion\"");
		assertContains("sabatons display name follows venous strider source", lang,
				"\"item.hemomancy.venous_strider_sabatons\": \"Venous Strider Sabatons\"");
		assertContains("venous pinion model texture", pinionModel, "\"layer0\": \"hemomancy:item/venous_pinion\"");
	}

	private static String readResource(String path) throws IOException {
		return read(RESOURCE_ROOT.resolve(path));
	}
}

package com.vincenthuto.hemomancy.common.item.harbinger;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

final class OrbOfPerspectiveResourceTest {
	@Test
	void exactRecipeRegistrationModelTextureTranslationTooltipAndDiscoveryExist() throws IOException {
		JsonObject recipe = json("src/main/resources/data/hemomancy/recipe/orb_of_perspective.json");
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertArrayEquals(new String[] {"MEM", "EBE", "MEM"},
				recipe.getAsJsonArray("pattern").asList().stream().map(e -> e.getAsString()).toArray(String[]::new));
		assertEquals("hemomancy:monolith_fragment", recipe.getAsJsonObject("key").getAsJsonObject("M").get("item").getAsString());
		assertEquals("minecraft:echo_shard", recipe.getAsJsonObject("key").getAsJsonObject("E").get("item").getAsString());
		assertEquals("hemomancy:blood_crystal_shard", recipe.getAsJsonObject("key").getAsJsonObject("B").get("item").getAsString());
		assertEquals("hemomancy:orb_of_perspective", recipe.getAsJsonObject("result").get("id").getAsString());

		JsonObject model = json("src/main/resources/assets/hemomancy/models/item/orb_of_perspective.json");
		assertEquals("minecraft:item/generated", model.get("parent").getAsString());
		assertEquals("hemomancy:item/orb_of_perspective",
				model.getAsJsonObject("textures").get("layer0").getAsString());
		BufferedImage texture = ImageIO.read(Path.of(
				"src/main/resources/assets/hemomancy/textures/item/orb_of_perspective.png").toFile());
		assertEquals(16, texture.getWidth());
		assertEquals(16, texture.getHeight());
		assertTrue(texture.getColorModel().hasAlpha());
		JsonObject language = json("src/main/resources/assets/hemomancy/lang/en_us.json");
		assertTrue(language.has("item.hemomancy.orb_of_perspective"));
		assertTrue(language.has("item.hemomancy.orb_of_perspective.tooltip"));
		assertTrue(Files.isRegularFile(Path.of("src/main/resources/data/hemomancy/dialogue_inquiry/mnemonist/hemomancy/orb_of_perspective.json")));

	}

	private static JsonObject json(String path) throws IOException {
		return JsonParser.parseString(Files.readString(Path.of(path))).getAsJsonObject();
	}
}

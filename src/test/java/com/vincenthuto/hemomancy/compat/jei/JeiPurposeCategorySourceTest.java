package com.vincenthuto.hemomancy.compat.jei;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** JEI lists every Harbinger rite under its purpose, beside the floorless Blood Structure category. */
final class JeiPurposeCategorySourceTest {

	@Test
	void everyPurposeCategoryHasItsText() throws IOException {
		JsonObject lang = JsonParser.parseString(Files.readString(
				Path.of("src/main/resources/assets/hemomancy/lang/en_us.json"))).getAsJsonObject();
		for (String key : List.of("hemomancy.jei.threshold_rite", "hemomancy.jei.dominion_rite",
				"hemomancy.jei.working_craft", "hemomancy.jei.communion_rite", "hemomancy.jei.craft.steps.self",
				"hemomancy.jei.craft.steps.world", "hemomancy.jei.craft.steps.bond")) {
			assertTrue(lang.has(key), "missing " + key);
		}
		for (String purpose : List.of("self", "world", "bond")) {
			String steps = lang.get("hemomancy.jei.craft.steps." + purpose).getAsString();
			assertTrue(steps.contains("its floor") && steps.contains("structure"),
					"special rites have their own floors, and many rites need a structure: " + steps);
		}
	}
}

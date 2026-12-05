package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.vincenthuto.hemomancy.support.ResourceReader;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The Crasis Lens (2026-12-04): vivianite glass in the middle of the grid, each enzyme in the slot where it is seeded on
 * the gauge's face, which is across from its own Temper. A cut shows the blood that runs into it, and is seeded with
 * that blood's contrary, so the slot at Flammeus's compass point holds the Frigid enzyme. The Gauge takes the Lens in
 * place of plain glass.
 */
class CrasisLensRecipeDataTest {
	private static final Map<EnumBloodTemper, String> ENZYME = Map.of(
			EnumBloodTemper.ANIMUS, "hemomancy:vivacious_enzyme",
			EnumBloodTemper.FLAMMEUS, "hemomancy:fervent_enzyme",
			EnumBloodTemper.DUCTILIS, "hemomancy:neurotic_enzyme",
			EnumBloodTemper.LUX, "hemomancy:incandescent_enzyme",
			EnumBloodTemper.MORTEM, "hemomancy:ruinous_enzyme",
			EnumBloodTemper.CONGEATIO, "hemomancy:frigid_enzyme",
			EnumBloodTemper.FERRIC, "hemomancy:ferric_enzyme",
			EnumBloodTemper.TENEBRIS, "hemomancy:umbral_enzyme");

	@Test
	void eachEnzymeSitsAcrossFromItsOwnTemper() {
		JsonObject recipe = ResourceReader.data("recipe/crasis_lens.json");
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals("hemomancy:crasis_lens", recipe.getAsJsonObject("result").get("id").getAsString());
		JsonArray pattern = recipe.getAsJsonArray("pattern");
		assertEquals(3, pattern.size(), "the lens fills the grid");
		JsonObject key = recipe.getAsJsonObject("key");
		assertEquals("hemomancy:vivianite_glass", item(key, pattern, 1, 1), "the glass in the middle");
		for (EnumBloodTemper cut : EnumBloodTemper.values()) {
			// The grid read as the face: wet up, hot to the right.
			double angle = Math.toRadians(HumoralRules.angle(cut));
			int column = 1 + (int) Math.round(Math.cos(angle));
			int row = 1 - (int) Math.round(Math.sin(angle));
			assertEquals(ENZYME.get(HumoralRules.opposite(cut)), item(key, pattern, column, row),
					"the " + cut + " cut is seeded with its contrary's enzyme");
		}
	}

	@Test
	void theGaugeIsBuiltRoundTheLens() {
		JsonObject recipe = ResourceReader.data("recipe/crasis_gauge.json");
		boolean lens = recipe.getAsJsonObject("key").entrySet().stream()
				.anyMatch(entry -> entry.getValue().getAsJsonObject().get("item").getAsString().equals("hemomancy:crasis_lens"));
		boolean glass = recipe.getAsJsonObject("key").entrySet().stream()
				.anyMatch(entry -> entry.getValue().getAsJsonObject().get("item").getAsString().equals("hemomancy:vivianite_glass"));
		assertEquals(true, lens, "the gauge takes the Crasis Lens");
		assertEquals(false, glass, "and no plain glass beside it");
	}

	private static String item(JsonObject key, JsonArray pattern, int column, int row) {
		char symbol = pattern.get(row).getAsString().charAt(column);
		return key.getAsJsonObject(String.valueOf(symbol)).get("item").getAsString();
	}
}

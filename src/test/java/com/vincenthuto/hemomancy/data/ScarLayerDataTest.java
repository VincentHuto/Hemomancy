package com.vincenthuto.hemomancy.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.ResourceReader;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The layer rules every Cerebral Scar recipe keeps (scar carving design, section 6). */
class ScarLayerDataTest {
	/** Scar id to the enzyme of its Temper; the tier and the former catalyst come from former-catalysts.txt. */
	private static final Map<String, String> ENZYME = new LinkedHashMap<>();

	static {
		temper("vivacious", "heart", "marrow", "phoenix");          // ANIMUS
		temper("fervent", "pyre", "sol", "corona");                  // FLAMMEUS
		temper("neurotic", "feral", "flux", "chimera");              // DUCTILIS
		temper("incandescent", "halo", "veil", "transcendence");     // LUX
		temper("ruinous", "blight", "wither", "oblivion");           // MORTEM
		temper("frigid", "rime", "glacier", "descendence");          // CONGEATIO
		temper("ferric", "thorn", "anvil", "crucible", "blood_honed"); // FERRIC
		temper("umbral", "shade", "moon", "eye");                    // TENEBRIS
	}

	private static void temper(String enzyme, String... scars) {
		for (String scar : scars) {
			ENZYME.put("scar_" + scar, "hemomancy:" + enzyme + "_enzyme");
		}
	}

	private record Former(int tier, String catalyst) {
	}

	private static Map<String, Former> formerCatalysts() {
		Map<String, Former> former = new LinkedHashMap<>();
		for (String line : SourceAssertions.read(RepoPaths.resolve("src/test/resources/scar/former-catalysts.txt")).split("\n")) {
			line = line.strip();
			if (line.isEmpty()) continue;
			String[] parts = line.split("\\s+");
			former.put(parts[0], new Former(Integer.parseInt(parts[1]), parts[2]));
		}
		return former;
	}

	private static JsonObject recipe(String scar) {
		return ResourceReader.data("recipe/scar/" + scar + ".json");
	}

	private static JsonArray layers(String scar) {
		JsonObject json = recipe(scar);
		assertTrue(json.has("layers") && json.get("layers").isJsonArray(), scar + " has a layers list");
		return json.getAsJsonArray("layers");
	}

	/** An ingredient written as its item id, or as {@code #tag}. */
	private static String offering(JsonElement ingredient) {
		JsonObject object = ingredient.getAsJsonObject();
		return object.has("tag") ? "#" + object.get("tag").getAsString() : object.get("item").getAsString();
	}

	private static int[] cellsPerLayer(String scar, int layerCount) {
		JsonArray rows = recipe(scar).getAsJsonArray("pattern");
		assertEquals(8, rows.size(), scar + " pattern rows");
		int[] cells = new int[layerCount + 1];
		for (JsonElement row : rows) {
			JsonArray columns = row.getAsJsonArray();
			assertEquals(8, columns.size(), scar + " pattern columns");
			for (JsonElement cell : columns) {
				int layer = cell.getAsInt();
				assertTrue(layer >= 0 && layer <= layerCount, scar + " cell names layer " + layer + " of " + layerCount);
				cells[layer]++;
			}
		}
		return cells;
	}

	@Test
	void everyScarHasTierPlusOneLayers() {
		Map<String, Former> former = formerCatalysts();
		assertEquals(25, former.size(), "former-catalysts.txt lists the 25 scars");
		assertEquals(former.keySet(), ENZYME.keySet(), "every scar has a Temper");
		for (var entry : former.entrySet()) {
			String scar = entry.getKey();
			int tier = entry.getValue().tier();
			assertEquals(tier, recipe(scar).get("tier").getAsInt(), scar + " tier");
			assertEquals(tier + 1, layers(scar).size(), scar + " offerings");
			int[] cells = cellsPerLayer(scar, tier + 1);
			for (int layer = 1; layer <= tier + 1; layer++) {
				assertTrue(cells[layer] > 0, scar + " layer " + layer + " has cells");
			}
		}
	}

	@Test
	void firstLayerIsTheTemperEnzyme() {
		for (var entry : ENZYME.entrySet()) {
			assertEquals(entry.getValue(), offering(layers(entry.getKey()).get(0)), entry.getKey() + " layer 1");
		}
	}

	@Test
	void lastLayerIsTheFormerCatalyst() {
		for (var entry : formerCatalysts().entrySet()) {
			JsonArray layers = layers(entry.getKey());
			assertEquals(entry.getValue().catalyst(), offering(layers.get(layers.size() - 1)), entry.getKey() + " last layer");
		}
	}

	@Test
	void tierTwoAndThreeCarryASanguineFormation() {
		for (var entry : formerCatalysts().entrySet()) {
			if (entry.getValue().tier() < 2) continue;
			assertEquals("hemomancy:sanguine_formation", offering(layers(entry.getKey()).get(1)), entry.getKey() + " layer 2");
		}
	}

	@Test
	void everyLayerHasAtLeastFourCells() {
		for (var entry : formerCatalysts().entrySet()) {
			int count = entry.getValue().tier() + 1;
			int[] cells = cellsPerLayer(entry.getKey(), count);
			for (int layer = 1; layer <= count; layer++) {
				assertTrue(cells[layer] >= 4, entry.getKey() + " layer " + layer + " has " + cells[layer] + " cells");
			}
		}
	}

	@Test
	void bloodHonedHasAPatternPaperRecipe() {
		JsonObject paper = ResourceReader.data("recipe/scar_template/scar_blood_honed.json");
		assertEquals("minecraft:crafting_shapeless", paper.get("type").getAsString());
		JsonArray ingredients = paper.getAsJsonArray("ingredients");
		assertEquals(2, ingredients.size());
		assertEquals("hemomancy:runic_motif_paper", offering(ingredients.get(0)));
		assertEquals("minecraft:enchanted_book", offering(ingredients.get(1)));
		JsonObject result = paper.getAsJsonObject("result");
		assertEquals("hemomancy:scar_pattern", result.get("id").getAsString());
		JsonArray ids = result.getAsJsonObject("components").getAsJsonObject("minecraft:custom_data").getAsJsonArray("ScarIds");
		assertEquals(1, ids.size());
		assertEquals("hemomancy:scar_blood_honed", ids.get(0).getAsString());
	}
}

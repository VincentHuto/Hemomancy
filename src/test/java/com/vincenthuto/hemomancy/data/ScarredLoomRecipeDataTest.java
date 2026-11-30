package com.vincenthuto.hemomancy.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.ResourceReader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Cerebral scars are carved in the Chamber and never held (2026-11-29), so no Loom recipe may take a scar item. The
 * five scarred recipes take that scar's catalyst, its last layer's offering, instead (the owner's ruling).
 */
class ScarredLoomRecipeDataTest {
	private static final Map<String, String> SCARRED = Map.of(
			"memory_blood_rush_scarred", "scar_heart",
			"memory_blood_eclipse_scarred", "scar_moon",
			"memory_hemorrhage_scarred", "scar_thorn",
			"memory_sanguine_ignition_scarred", "scar_phoenix",
			"memory_umbral_step_scarred", "scar_shade");

	@Test
	void noLoomRecipeTakesAScarItem() throws IOException {
		List<String> found = new ArrayList<>();
		try (Stream<Path> files = Files.walk(RepoPaths.DATA.resolve("recipe/memory_weaving"))) {
			for (Path file : files.filter(path -> path.toString().endsWith(".json")).sorted().toList()) {
				List<String> items = new ArrayList<>();
				collectItems(ResourceReader.json(RepoPaths.MAIN_RESOURCES.relativize(file).toString()
						.replace('\\', '/')), items);
				for (String item : items) {
					if (item.startsWith("hemomancy:scar_") && !item.equals("hemomancy:scar_pattern")) {
						found.add(file.getFileName() + " takes " + item);
					}
				}
			}
		}
		assertEquals(List.of(), found, "a Loom recipe names a scar item, which players can no longer hold");
	}

	@Test
	void theScarredRecipesTakeTheirScarsCatalyst() {
		for (Map.Entry<String, String> entry : SCARRED.entrySet()) {
			JsonArray layers = ResourceReader.data("recipe/scar/" + entry.getValue() + ".json").getAsJsonArray("layers");
			String catalyst = layers.get(layers.size() - 1).getAsJsonObject().get("item").getAsString();
			JsonArray catalysts = ResourceReader.data("recipe/memory_weaving/" + entry.getKey() + ".json")
					.getAsJsonArray("catalysts");
			assertEquals(1, catalysts.size(), entry.getKey());
			assertEquals(catalyst, catalysts.get(0).getAsJsonObject().get("item").getAsString(),
					entry.getKey() + " takes " + entry.getValue() + "'s last-layer offering");
		}
	}

	private static void collectItems(JsonElement element, List<String> into) {
		if (element.isJsonArray()) {
			for (JsonElement child : element.getAsJsonArray()) collectItems(child, into);
		} else if (element.isJsonObject()) {
			for (Map.Entry<String, JsonElement> field : element.getAsJsonObject().entrySet()) {
				JsonElement value = field.getValue();
				if ((field.getKey().equals("item") || field.getKey().equals("result") || field.getKey().equals("id"))
						&& value.isJsonPrimitive()) {
					into.add(value.getAsString());
				} else {
					collectItems(value, into);
				}
			}
		}
	}
}

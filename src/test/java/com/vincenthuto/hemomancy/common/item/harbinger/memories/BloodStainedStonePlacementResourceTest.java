package com.vincenthuto.hemomancy.common.item.harbinger.memories;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class BloodStainedStonePlacementResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private BloodStainedStonePlacementResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String blockstate = read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/blockstates/placed_blood_stained_stone.json"));
		String model = read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/models/block/placed_blood_stained_stone.json"));
		String lootTable = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/loot_table/blocks/placed_blood_stained_stone.json"));

		assertContains("blockstate points at marker model", blockstate,
				"\"model\": \"hemomancy:block/placed_blood_stained_stone\"");
		assertContains("model uses item texture", model,
				"\"stone\": \"hemomancy:item/blood_stained_stone\"");
		assertContains("model is cutout", model, "\"render_type\": \"cutout\"");
		assertContains("model starts inset on ground", model, "\"from\": [2, 0, 2]");
		assertContains("model has sprite thickness", model, "\"to\": [14, 2, 14]");
		assertContains("marker drops the original item", lootTable,
				"\"name\": \"hemomancy:blood_stained_stone\"");
	}
}

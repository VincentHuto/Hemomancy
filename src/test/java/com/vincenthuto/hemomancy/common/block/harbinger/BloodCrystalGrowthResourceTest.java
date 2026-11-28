package com.vincenthuto.hemomancy.common.block.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class BloodCrystalGrowthResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private BloodCrystalGrowthResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String crystalBlockstate = readResource("assets/hemomancy/blockstates/blood_crystal.json");
		String crystalLoot = readResource("data/hemomancy/loot_table/blocks/blood_crystal.json");

		assertDoesNotExist("blood crystal bud blockstate should be removed",
				RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/blood_crystal_bud.json"));
		assertDoesNotExist("blood crystal bud item model should be removed",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/item/blood_crystal_bud.json"));
		assertDoesNotExist("blood crystal bud loot table should be removed",
				RESOURCE_ROOT.resolve("data/hemomancy/loot_table/blocks/blood_crystal_bud.json"));

		for (int age = 0; age <= 3; age++) {
			assertContains("blood crystal blockstate should include age " + age, crystalBlockstate,
					"\"age\": \"" + age + "\"");
			assertContains("blood crystal blockstate should use staged blood crystal model " + age, crystalBlockstate,
					"\"model\": \"hemomancy:block/blood_crystal_stage" + age + "\"");
			assertExists("blood crystal stage model " + age,
					RESOURCE_ROOT.resolve("assets/hemomancy/models/block/blood_crystal_stage" + age + ".json"));
		}

		assertContains("blood crystal loot should condition immature shard drops on age 2", crystalLoot,
				"\"age\": \"2\"");
		assertContains("blood crystal loot should condition mature shard drops on age 3", crystalLoot,
				"\"age\": \"3\"");
		assertNotContains("blood crystal loot should not mention bud ids", crystalLoot,
				"blood_crystal_bud");
	}

	private static String readResource(String path) throws IOException {
		return read(RESOURCE_ROOT.resolve(path));
	}

	private static void assertExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}

	private static void assertDoesNotExist(String label, Path path) {
		if (Files.exists(path)) {
			throw new AssertionError(label + ": found " + path);
		}
	}
}

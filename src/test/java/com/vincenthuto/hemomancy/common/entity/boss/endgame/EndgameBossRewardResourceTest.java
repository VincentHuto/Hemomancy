package com.vincenthuto.hemomancy.common.entity.boss.endgame;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class EndgameBossRewardResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	@Test
	void endgameBossRewardsAreWired() throws IOException {
		String memoryModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/memory_of_vesper.json"));
		String tendrilModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/mycophant_tendril.json"));
		Path tendrilTexture = RESOURCE_ROOT.resolve("assets/hemomancy/textures/item/mycophant_tendril.png");
		String mycophantLoot = read(RESOURCE_ROOT.resolve("data/hemomancy/loot_table/entities/mycophant.json"));
		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		// The victory's experience is proved live by VesperOrdealRecoveryGameTests (07 T4), not by its source text.
		if (Files.exists(RESOURCE_ROOT.resolve("data/hemomancy/loot_table/entities/vesper_evening_star.json"))) {
			throw new AssertionError("the Evening Star has no loot table: its Memory comes through the ordeal");
		}
		assertGuaranteedEntityDrop("Mycophant loot table guarantees Tendril", mycophantLoot,
				"hemomancy:mycophant_tendril");
		assertContains("Memory of Vesper model delegates to custom renderer", memoryModel,
				"\"parent\": \"builtin/entity\"");
		assertContains("Memory of Vesper model has a particle fallback", memoryModel,
				"\"particle\": \"hemomancy:item/qliphoth_pome\"");
		assertContains("Tendril model uses a generated item sprite", tendrilModel,
				"\"parent\": \"minecraft:item/generated\"");
		assertContains("Tendril model points at its own texture", tendrilModel,
				"\"layer0\": \"hemomancy:item/mycophant_tendril\"");
		assertNotContains("Tendril model no longer borrows erythrocoral visuals", tendrilModel,
				"erythrocoral_tendril");
		assertPngDimensions("Tendril has its own 16x16 sprite texture", tendrilTexture, 16, 16);
		assertContains("Memory of Vesper has a lang key", lang,
				"\"item.hemomancy.memory_of_vesper\": \"Memory of Vesper\"");
		assertContains("Mycophant Tendril has a lang key", lang,
				"\"item.hemomancy.mycophant_tendril\": \"Mycophant Tendril\"");
	}

	private static void assertPngDimensions(String label, Path path, int expectedWidth, int expectedHeight)
			throws IOException {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
		byte[] bytes = Files.readAllBytes(path);
		if (bytes.length < 24 || bytes[0] != (byte) 0x89 || bytes[1] != 0x50 || bytes[2] != 0x4E
				|| bytes[3] != 0x47) {
			throw new AssertionError(label + ": not a PNG " + path);
		}
		int width = ((bytes[16] & 0xFF) << 24) | ((bytes[17] & 0xFF) << 16) | ((bytes[18] & 0xFF) << 8)
				| (bytes[19] & 0xFF);
		int height = ((bytes[20] & 0xFF) << 24) | ((bytes[21] & 0xFF) << 16) | ((bytes[22] & 0xFF) << 8)
				| (bytes[23] & 0xFF);
		if (width != expectedWidth || height != expectedHeight) {
			throw new AssertionError(
					label + ": expected " + expectedWidth + "x" + expectedHeight + " but was " + width + "x" + height);
		}
	}

	private static void assertGuaranteedEntityDrop(String label, String lootTable, String itemName) {
		assertContains(label, lootTable, "\"type\": \"minecraft:entity\"");
		assertContains(label, lootTable, "\"rolls\": 1");
		assertContains(label, lootTable, "\"type\": \"minecraft:item\"");
		assertContains(label, lootTable, "\"name\": \"" + itemName + "\"");
		assertNotContains(label, lootTable, "\"conditions\"");
	}
}

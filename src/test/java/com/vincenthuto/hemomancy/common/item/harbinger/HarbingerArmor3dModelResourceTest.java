package com.vincenthuto.hemomancy.common.item.harbinger;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

class HarbingerArmor3dModelResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	@Test
	void harbingerArmorModelsAreWired() throws IOException {

		assertItemModelParent("blood_lust_helm", "builtin/entity");
		assertItemModelParent("blood_lust_helm_tengu", "builtin/entity");
		assertItemModelParent("blood_lust_helm_grinning", "builtin/entity");
		assertItemModelParent("blood_lust_helm_lodestone", "builtin/entity");
		assertItemModelParent("blood_lust_helm_velorum", "builtin/entity");
		assertItemModelParent("blood_lust_chest", "builtin/entity");
		assertItemModelParent("blood_lust_legs", "builtin/entity");
		assertItemModelParent("blood_lust_boots", "builtin/entity");
		assertItemModelParent("silent_archon_helm", "builtin/entity");
		assertItemModelParent("silent_archon_chestplate", "builtin/entity");
		assertItemModelParent("silent_archon_leggings", "builtin/entity");
		assertItemModelParent("silent_archon_boots", "builtin/entity");
		assertItemModelParent("barbed_helm", "builtin/entity");
		assertItemModelParent("barbed_chestplate", "builtin/entity");
		assertItemModelParent("barbed_leggings", "builtin/entity");
		assertItemModelParent("barbed_boots", "builtin/entity");
		assertItemModelParent("chitinite_helm", "builtin/entity");
		assertItemModelParent("chitinite_chestplate", "builtin/entity");
		assertItemModelParent("chitinite_leggings", "builtin/entity");
		assertItemModelParent("chitinite_boots", "builtin/entity");
		assertItemModelParent("unstained_helm", "builtin/entity");
		assertItemModelParent("unstained_chestplate", "builtin/entity");
		assertItemModelParent("unstained_leggings", "builtin/entity");
		assertItemModelParent("unstained_boots", "builtin/entity");
		assertItemModelParent("venous_strider_sabatons", "builtin/entity");
		assertItemModelParent("covenant_mantle", "builtin/entity");
		assertItemModelParent("marrow_crown", "builtin/entity");
		assertItemModelParent("hemolymphopoda_headpiece", "builtin/entity");

		assertItemModelParent("hematic_iron_helm", "minecraft:item/generated");

		assertImageSize("venous strider sabatons worn texture",
				"assets/hemomancy/textures/models/armor/venous_strider_layer_1.png", 256, 128);
		assertImageSize("silent archon outer worn texture",
				"assets/hemomancy/textures/models/armor/silent_archon_layer_1.png", 128, 128);
		assertImageSize("silent archon inner worn texture",
				"assets/hemomancy/textures/models/armor/silent_archon_layer_2.png", 256, 128);
		assertImageSize("covenant mantle worn texture",
				"assets/hemomancy/textures/models/armor/covenant_mantle_layer_1.png", 256, 128);
	}

	private static void assertItemModelParent(String item, String parent) throws IOException {
		String model = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/" + item + ".json"));
		assertContains("model parent for " + item, model, "\"parent\": \"" + parent + "\"");
	}

	private static void assertImageSize(String label, String relativePath, int width, int height) throws IOException {
		Path path = RESOURCE_ROOT.resolve(relativePath);
		assertExists(label, path);
		BufferedImage image = ImageIO.read(path.toFile());
		if (image == null) {
			throw new AssertionError(label + ": not a readable image " + path);
		}
		if (image.getWidth() != width || image.getHeight() != height) {
			throw new AssertionError(label + ": expected " + width + "x" + height + " but found "
					+ image.getWidth() + "x" + image.getHeight() + " at " + path);
		}
	}

	private static String read(Path path) throws IOException {
		assertExists("source", path);
		return Files.readString(path).replace("\r\n", "\n");
	}

	private static void assertExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}

}

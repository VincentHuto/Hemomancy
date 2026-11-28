package com.vincenthuto.hemomancy.common.item.armor;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class PrismaticArmorModelResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	@Test
	void prismaticArmorModelIsWired() throws IOException {

		for (String piece : new String[] {"helm", "chestplate", "leggings", "boots"}) {
			String itemModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/prismatic_" + piece + ".json"));
			assertContains("prismatic " + piece + " should use the custom stack renderer", itemModel,
					"\"parent\": \"builtin/entity\"");
		}

		assertTextureSize("Prismatic layer 1 should use the puppeteer atlas size",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/models/armor/prismatic_layer_1.png"), 128, 128);
		assertTextureSize("Prismatic layer 2 should use the puppeteer atlas size",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/models/armor/prismatic_layer_2.png"), 128, 128);
	}

	private static void assertTextureSize(String label, Path path, int expectedWidth, int expectedHeight) throws IOException {
		var image = ImageIO.read(path.toFile());
		if (image == null) {
			throw new AssertionError(label + ": not a readable image at " + path);
		}
		if (image.getWidth() != expectedWidth || image.getHeight() != expectedHeight) {
			throw new AssertionError(label + ": expected " + expectedWidth + "x" + expectedHeight + " but got "
					+ image.getWidth() + "x" + image.getHeight());
		}
	}
}

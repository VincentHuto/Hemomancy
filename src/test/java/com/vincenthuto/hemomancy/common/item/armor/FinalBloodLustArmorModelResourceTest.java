package com.vincenthuto.hemomancy.common.item.armor;

import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

/** The three final Blood Lust sets draw from their own stack renderer and readable armour atlases. */
public final class FinalBloodLustArmorModelResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private FinalBloodLustArmorModelResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		assertFinalSet("edacious", 256, 256);
		assertFinalSet("sheolic", 128, 128);
		assertFinalSet("phantasmal", 128, 128);
	}

	private static void assertFinalSet(String prefix, int expectedWidth, int expectedHeight) throws IOException {
		for (String piece : new String[] {"helm", "chest", "legs", "boots"}) {
			String itemModel = read(RESOURCE_ROOT.resolve(
					"assets/hemomancy/models/item/" + prefix + "_blood_lust_" + piece + ".json"));
			assertContains(prefix + " " + piece + " should use the custom stack renderer", itemModel,
					"\"parent\": \"builtin/entity\"");
		}
		for (int layer = 1; layer <= 2; layer++) {
			assertTextureSize(prefix + " layer " + layer + " should be a readable armor atlas",
					RESOURCE_ROOT.resolve("assets/hemomancy/textures/models/armor/" + prefix + "_blood_lust_layer_" + layer + ".png"),
					expectedWidth, expectedHeight);
		}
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

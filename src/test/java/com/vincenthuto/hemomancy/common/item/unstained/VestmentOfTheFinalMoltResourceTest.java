package com.vincenthuto.hemomancy.common.item.unstained;

import org.junit.jupiter.api.Test;

import com.vincenthuto.hemomancy.support.ResourceReader;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

class VestmentOfTheFinalMoltResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	@Test
	void vestmentOfTheFinalMoltIsWired() throws IOException {
		String lang = ResourceReader.text("assets/hemomancy/lang/en_us.json");

		assertContains("item name", lang,
				"\"item.hemomancy.vestment_of_the_final_molt\": \"Vestment of the Final Molt\"");
		assertContains("item tooltip", lang, "\"tooltip.hemomancy.vestment_of_the_final_molt\"");

		assertItemModelParent("vestment_of_the_final_molt", "builtin/entity");
		assertImageSize("vestment item texture",
				"assets/hemomancy/textures/item/vestment_of_the_final_molt.png", 16, 16);
		assertImageSize("vestment worn texture",
				"assets/hemomancy/textures/models/armor/vestment_of_the_final_molt_layer_1.png", 128, 256);
	}

	private static void assertItemModelParent(String item, String parent) throws IOException {
		String model = ResourceReader.text("assets/hemomancy/models/item/" + item + ".json");
		assertContains("model parent for " + item, model, "\"parent\": \"" + parent + "\"");
	}

	private static void assertImageSize(String label, String relativePath, int width, int height) throws IOException {
		Path path = RESOURCE_ROOT.resolve(relativePath);
		assertExists(label, path);
		var image = ImageIO.read(path.toFile());
		if (image == null) {
			throw new AssertionError(label + ": not a readable image " + path);
		}
		if (image.getWidth() != width || image.getHeight() != height) {
			throw new AssertionError(label + ": expected " + width + "x" + height + " but found "
					+ image.getWidth() + "x" + image.getHeight() + " at " + path);
		}
	}

	private static void assertExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}
}

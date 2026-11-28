package com.vincenthuto.hemomancy.client.render.item;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;

class QliphothSeedItemRendererSourceTest {
	private static final Path ITEM_MODEL = Path.of(
			"src/main/resources/assets/hemomancy/models/item/qliphoth_seed.json");
	private static final Path LANG = Path.of(
			"src/main/resources/assets/hemomancy/lang/en_us.json");

	@Test
	void seedRendererKeepsItsShapeAndTooltip() throws IOException {
		String itemModel = Files.readString(ITEM_MODEL);
		String lang = Files.readString(LANG);
		assertContains("seed tooltip should be present in the runtime language file",
				lang, "\"item.hemomancy.qliphoth_seed.tooltip.use\"");
		assertContains("seed item model should use the builtin entity renderer path",
				itemModel, "\"parent\": \"builtin/entity\"");
		assertNotContains("seed item model should not be the old flat sprite",
				itemModel, "\"parent\": \"item/generated\"");
	}
}

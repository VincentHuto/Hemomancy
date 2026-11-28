package com.vincenthuto.hemomancy.common.item.harbinger.tile;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

class SpecimenJarItemRendererSourceTest {
	private static final Path ITEM_MODEL = Path.of(
			"src/main/resources/assets/hemomancy/models/item/specimen_jar.json");

	@Test
	void specimenJarItemRendererIsWired() throws IOException {

		String model = Files.readString(ITEM_MODEL).replace("\r\n", "\n");
		assertContains("specimen jar item model opts into custom item rendering", model,
				"\"parent\": \"builtin/entity\"");

	}
}

package com.vincenthuto.hemomancy.common.item;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class MonolithFragmentResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	@Test
	void monolithFragmentIsWired() throws IOException {
		String model = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/monolith_fragment.json"));
		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		assertContains("fragment model delegates to custom renderer", model,
				"\"parent\": \"builtin/entity\"");
		assertContains("fragment model has a valid particle texture", model,
				"\"particle\": \"hemomancy:item/qliphoth_pome\"");
		assertContains("fragment display name is localized", lang,
				"\"item.hemomancy.monolith_fragment\": \"Monolith Fragment\"");
	}
}

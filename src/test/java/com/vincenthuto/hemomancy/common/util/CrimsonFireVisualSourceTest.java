package com.vincenthuto.hemomancy.common.util;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

class CrimsonFireVisualSourceTest {
	@Test
	void crimsonFireIsWiredFromHelperToRenderer() {
		String mixinConfig = SourceAssertions.read("src/main/resources/hemomancy.mixins.json");

		assertContains("mixin config registers dispatcher mixin", mixinConfig, "\"MixinEntityRenderDispatcher\"");

	}
}

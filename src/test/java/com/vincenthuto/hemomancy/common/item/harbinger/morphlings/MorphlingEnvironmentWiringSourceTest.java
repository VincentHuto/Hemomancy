package com.vincenthuto.hemomancy.common.item.harbinger.morphlings;

import com.vincenthuto.hemomancy.support.ResourceReader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class MorphlingEnvironmentWiringSourceTest {
	@Test
	void powderSnowTraversalIsRegisteredInTheMainMixinConfig() {
		String mixins = ResourceReader.text("hemomancy.mixins.json");

		assertTrue(mixins.contains("\"MixinPowderSnowBlock\""));
	}
}

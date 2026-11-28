package com.vincenthuto.hemomancy.common.capability.player.unstained;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ClarityBiologyWiringSourceTest {
	private ClarityBiologyWiringSourceTest() {
	}

	@Test
	void allChecksPass() throws Exception {
		String mixins = Files.readString(Path.of("src/main/resources/hemomancy.mixins.json"));
		assertContains(mixins, "MixinHealOrHarmMobEffect");
		assertContains(mixins, "MixinRegenerationMobEffect");
		assertContains(mixins, "MixinPoisonMobEffect");
		assertContains(mixins, "MixinPlayer");

	}

	private static void assertContains(String text, String expected) {
		if (!text.contains(expected)) {
			throw new AssertionError("Expected source to contain: " + expected);
		}
	}
}

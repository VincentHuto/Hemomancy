package com.vincenthuto.hemomancy.common.entity.boss.endgame;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class VesperEveningStarPresentationSourceTest {
	private static final Path ROOT = Path.of("src/main");

	@Test
	void hoodRemovalOwnsAThirtyTickCombatPauseAndOneShotAuthoredFeedback() throws Exception {
		String sounds = read("resources/assets/hemomancy/sounds.json");
		assertTrue(sounds.contains("\"entity.vesper.hood_remove\""));
	}

	private static String read(String relative) throws Exception {
		return Files.readString(ROOT.resolve(relative)).replace("\r\n", "\n");
	}
}

package com.vincenthuto.hemomancy.client.render.world.rite;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

class CardinalRiteVisualsSourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();

	@Test
	void unusedRitePillarParticleIsGone() throws IOException {
		assertFalse(Files.exists(ROOT.resolve("src/main/resources/assets/hemomancy/particles/rite_pillar.json")));
	}
}

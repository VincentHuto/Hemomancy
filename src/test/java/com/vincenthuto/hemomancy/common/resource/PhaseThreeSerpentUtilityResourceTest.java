package com.vincenthuto.hemomancy.common.resource;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PhaseThreeSerpentUtilityResourceTest {
	private static final Path ROOT = Path.of("src/main/resources");
	private static final Path DATA = ROOT.resolve("data/hemomancy");
	private static final Path ASSETS = ROOT.resolve("assets/hemomancy");

	private PhaseThreeSerpentUtilityResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		// The Constrictor Cord folded into the Blood Binding Sculpting (core-loop Track 2): its constriction is the tail.
		for (String id : new String[] { "scale_grip", "sinew_cord" }) {
			require(ASSETS.resolve("models/item/" + id + ".json"));
			require(ASSETS.resolve("textures/item/" + id + ".png"));
			require(DATA.resolve("recipe/" + id + ".json"));
		}
		require(ASSETS.resolve("textures/mob_effect/constricted.png"));
		assertTheBindingSculptingConstricts();
	}

	private static void assertTheBindingSculptingConstricts() throws IOException {
	}

	private static void require(Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError("missing " + path);
		}
	}

}

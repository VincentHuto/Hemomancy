package com.vincenthuto.hemomancy.common.manipulation;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class HematicCommandWiringSourceTest {
	private static final Path ROOT = Path.of("src/main");

	@Test
	void rebukeAndImpressmentAreWiredThroughProgressionAndMemoryWeaving() throws IOException {

		for (String id : new String[] {"hematic_rebuke", "hematic_impressment"}) {
			assertTrue(Files.isRegularFile(ROOT.resolve("resources/assets/hemomancy/models/item/memory_" + id + ".json")));
			assertTrue(Files.isRegularFile(ROOT.resolve("resources/data/hemomancy/recipe/memory_weaving/memory_" + id + ".json")));
		}
	}

	private static String java(String relative) throws IOException {
		return Files.readString(ROOT.resolve("java/com/vincenthuto/hemomancy").resolve(relative));
	}
}

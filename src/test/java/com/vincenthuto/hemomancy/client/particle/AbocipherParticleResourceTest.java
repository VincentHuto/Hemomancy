package com.vincenthuto.hemomancy.client.particle;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class AbocipherParticleResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");
	private static final String[] LETTERS = {
			"a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m",
			"n", "o", "p", "q", "r", "s", "t", "u", "v", "w", "x", "y", "z"
	};

	private AbocipherParticleResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String particleDefinition = read(RESOURCE_ROOT.resolve("assets/hemomancy/particles/abocipher.json"));

		int textureCount = 0;
		for (String letter : LETTERS) {
			String texture = "\"hemomancy:abocipher/" + letter + "\"";
			assertContains("abocipher particle should include texture " + letter,
					particleDefinition, texture);
			assertPathExists("abocipher particle texture " + letter,
					RESOURCE_ROOT.resolve("assets/hemomancy/textures/particle/abocipher/" + letter + ".png"));
			textureCount++;
		}
		assertCount("abocipher particle should include exactly the 26 letter textures",
				particleDefinition, "\"hemomancy:abocipher/", textureCount);
	}

	private static void assertPathExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}

	private static void assertCount(String label, String text, String needle, int expected) {
		int count = 0;
		int index = text.indexOf(needle);
		while (index >= 0) {
			count++;
			index = text.indexOf(needle, index + needle.length());
		}
		if (count != expected) {
			throw new AssertionError(label + ": expected " + expected + " but got " + count);
		}
	}
}

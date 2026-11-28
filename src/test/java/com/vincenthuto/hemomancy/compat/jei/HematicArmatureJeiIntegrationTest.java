package com.vincenthuto.hemomancy.compat.jei;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class HematicArmatureJeiIntegrationTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private HematicArmatureJeiIntegrationTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		assertContains("language should name the Armature JEI category", lang,
				"\"hemomancy.jei.hematic_armature\": \"Hematic Armature\"");
	}
}

package com.vincenthuto.hemomancy.client.render.world;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class SilentArchonMonolithDepthSourceTest {
	private static final Path NORMAL_MONOLITH_FRAGMENT = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/item/monolith_fragment.fsh");
	private static final Path SKY_SHADER_JSON = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/silent_archon_sky_monolith.json");
	private static final Path REFERENCE = Path.of("docs/HEMOMANCY_REFERENCE.md");

	private SilentArchonMonolithDepthSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String normalMonolithFragment = read(NORMAL_MONOLITH_FRAGMENT);
		String reference = read(REFERENCE);

		assertContains("normal monolith fragment remains fog-aware for sky depth", normalMonolithFragment,
				"linear_fog(");
		assertMissing("unused no-fog sky monolith shader json", SKY_SHADER_JSON);
		assertContains("reference documents depth-preserving fogged monolith pillars", reference,
				"fog-aware Monolith surface shader family");
	}

	private static void assertMissing(String label, Path path) {
		if (Files.exists(path)) {
			throw new AssertionError(label + ": still exists " + path);
		}
	}
}

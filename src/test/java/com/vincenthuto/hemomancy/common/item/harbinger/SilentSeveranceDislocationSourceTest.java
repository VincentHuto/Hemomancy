package com.vincenthuto.hemomancy.common.item.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class SilentSeveranceDislocationSourceTest {
	private static final Path RESOURCES_ROOT = Path.of("src/main/resources");
	private static final Path DOCS_ROOT = Path.of("docs");

	private SilentSeveranceDislocationSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String lang = read(RESOURCES_ROOT.resolve(
				"assets/hemomancy/lang/en_us.json"));
		String docs = read(DOCS_ROOT.resolve("HEMOMANCY_REFERENCE.md"));

		assertContains("effect translated", lang,
				"\"effect.hemomancy.monolithic_dislocation\": \"Monolithic Dislocation\"");

		assertContains("docs mention dislocation", docs, "Monolithic Dislocation");
		assertContains("docs mention incoming exceptions", docs, "blood manipulations and living weapons");
		assertContains("docs mention offense lock", docs, "cannot deal damage");
	}
}

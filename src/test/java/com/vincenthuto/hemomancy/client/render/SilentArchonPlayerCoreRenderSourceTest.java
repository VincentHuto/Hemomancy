package com.vincenthuto.hemomancy.client.render;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class SilentArchonPlayerCoreRenderSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");
	private static final Path DOCS_ROOT = Path.of("docs");

	private SilentArchonPlayerCoreRenderSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String mixinJson = read(RESOURCE_ROOT.resolve("hemomancy.mixins.json"));
		String docs = read(DOCS_ROOT.resolve("HEMOMANCY_REFERENCE.md"));

		assertContains("mixin is registered", mixinJson, "MixinLivingEntityRenderer");

		assertContains("docs mention monolith core", docs, "monolith core");
		assertContains("docs mention translucent armor", docs, "translucent Silent Archon armor");
	}
}

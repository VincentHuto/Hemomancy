package com.vincenthuto.hemomancy.common.item.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class SilentSlippingNoClipSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");
	private static final Path DOCS_ROOT = Path.of("docs");

	private SilentSlippingNoClipSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String mixins = read(RESOURCE_ROOT.resolve("hemomancy.mixins.json"));
		String docs = read(DOCS_ROOT.resolve("HEMOMANCY_REFERENCE.md"));

		assertContains("entity mixin registered", mixins, "\"MixinEntity\"");

		assertContains("local player mixin registered", mixins, "\"MixinLocalPlayer\"");

		assertContains("docs mention movement-collision reinforcement", docs,
				"reinforced at the movement collision boundary");
		assertContains("docs mention shard-only slipping pulses", docs, "small shard-only pulses");
	}
}

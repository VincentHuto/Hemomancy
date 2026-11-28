package com.vincenthuto.hemomancy.mixin;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class MixinConfigResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");
	private static final Path MODS_TOML = RESOURCE_ROOT.resolve("META-INF/neoforge.mods.toml");
	private static final Path MAIN_MIXIN_CONFIG = RESOURCE_ROOT.resolve("hemomancy.mixins.json");

	private MixinConfigResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String modsToml = read(MODS_TOML);
		String mixinConfig = read(MAIN_MIXIN_CONFIG);

		assertContains("neoforge.mods.toml should declare the main mixin config",
				modsToml, "config=\"hemomancy.mixins.json\"");
		assertContains("main mixin config should include the Silent Archon player core renderer hook",
				mixinConfig, "\"MixinLivingEntityRenderer\"");
		assertContains("main mixin config should match the Java 21 mod target",
				mixinConfig, "\"compatibilityLevel\": \"JAVA_21\"");
	}
}

package com.vincenthuto.hemomancy.common.item.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class PhantasmalMasqueradeSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private PhantasmalMasqueradeSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String damageType = read(RESOURCE_ROOT.resolve("data/hemomancy/damage_type/phantasmal_echo.json"));
		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		assertContains("damage type id", damageType, "phantasmal_echo");
		assertContains("lang death message", lang, "\"death.attack.phantasmal_echo\":");
	}
}

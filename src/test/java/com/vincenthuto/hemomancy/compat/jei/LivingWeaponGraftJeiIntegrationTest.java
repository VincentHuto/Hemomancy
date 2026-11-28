package com.vincenthuto.hemomancy.compat.jei;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class LivingWeaponGraftJeiIntegrationTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private LivingWeaponGraftJeiIntegrationTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		assertContains("language names living weapon graft JEI category", lang,
				"\"hemomancy.jei.living_weapon_graft\": \"Living Weapon Grafts\"");
		assertContains("language uses a short living weapon graft hint", lang,
				"\"hemomancy.jei.living_weapon_graft.hint\": \"Brazier Blood Absorption\"");
	}
}

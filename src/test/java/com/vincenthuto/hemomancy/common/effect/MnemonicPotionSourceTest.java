package com.vincenthuto.hemomancy.common.effect;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

public final class MnemonicPotionSourceTest {
	private static final Path LANG = Path.of("src/main/resources/assets/hemomancy/lang/en_us.json");
	private static final Path MOB_EFFECT_TEXTURES = Path.of("src/main/resources/assets/hemomancy/textures/mob_effect");

	private MnemonicPotionSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String lang = Files.readString(LANG).replace("\r\n", "\n");

		assertContains("Whispers lang", lang, "\"effect.hemomancy.mnemonic_whispers\"");
		assertContains("Screams lang", lang, "\"effect.hemomancy.mnemonic_screams\"");
		assertContains("Whispers potion lang", lang,
				"\"item.minecraft.potion.effect.potion_of_mnemonic_whispers\"");
		assertTextureExists("Mnemonic Whispers icon", "mnemonic_whispers.png");
		assertTextureExists("Mnemonic Screams icon", "mnemonic_screams.png");
		assertTextureExists("Blood Drunkenness icon", "blood_drunkenness.png");
	}

	private static void assertTextureExists(String label, String fileName) {
		if (!Files.exists(MOB_EFFECT_TEXTURES.resolve(fileName))) {
			throw new AssertionError(label + ": missing " + MOB_EFFECT_TEXTURES.resolve(fileName));
		}
	}
}

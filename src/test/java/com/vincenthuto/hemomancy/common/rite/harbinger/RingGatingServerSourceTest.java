package com.vincenthuto.hemomancy.common.rite.harbinger;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

final class RingGatingServerSourceTest {

	static String read(String path) throws IOException {
		return Files.readString(Path.of(path)).replace("\r\n", "\n");
	}

	// Which rites start with gated rings is behaviour: rite_kind_validation starts a ceremony and a station upgrade
	// gated, and a Working craft (no anchors) ungated, through CardinalRiteActivation.

	@Test
	void theStingIsRegisteredWithASubtitle() throws IOException {
		String sounds = read("src/main/resources/assets/hemomancy/sounds.json");
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");
		assertTrue(sounds.contains("\"rite.ring_open\": {\"subtitle\": \"subtitle.hemomancy.rite.ring_open\""));
		assertTrue(lang.contains("\"subtitle.hemomancy.rite.ring_open\":"));
	}
}

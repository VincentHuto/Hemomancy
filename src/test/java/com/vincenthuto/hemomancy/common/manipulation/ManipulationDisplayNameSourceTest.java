package com.vincenthuto.hemomancy.common.manipulation;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Player-facing manipulation names come from {@code hemomancy.manipulation.<id>} when the lang has one (Osseous
 * Bloom displays as Crystalline Bloom) and fall back to the ID-derived name otherwise. Source-level because the
 * display sites are client screens.
 */
class ManipulationDisplayNameSourceTest {

	/** Enum display names are lang keys (AGENTS.md): the Reliquary names a Temper, rank, type and section as the radial does. */

	@Test
	void crystallineBloomRenameIsLangOnly() throws IOException {
		JsonObject lang = JsonParser.parseString(Files.readString(
				Path.of("src/main/resources/assets/hemomancy/lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
		assertEquals("Crystalline Bloom", lang.get("hemomancy.manipulation.osseous_bloom").getAsString());
	}
}

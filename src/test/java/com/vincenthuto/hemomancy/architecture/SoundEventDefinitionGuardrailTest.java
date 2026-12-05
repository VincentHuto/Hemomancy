package com.vincenthuto.hemomancy.architecture;

import com.google.gson.JsonObject;
import com.vincenthuto.hemomancy.support.ResourceReader;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every sound event {@code SoundInit} registers by name is defined at the root of {@code sounds.json}. A definition
 * nested inside another event's object still parses, so the game loads, and the registered event plays silence.
 */
class SoundEventDefinitionGuardrailTest {
	private static final Pattern REGISTER = Pattern.compile("registerSoundEvent\\(\"([^\"]+)\"\\)");

	@Test
	void everyNamedSoundEventHasARootDefinition() {
		String init = SourceAssertions.readMainJava("common/init/SoundInit.java");
		JsonObject sounds = ResourceReader.jsonObject("assets/hemomancy/sounds.json");
		List<String> missing = new ArrayList<>();
		Matcher matcher = REGISTER.matcher(init);
		while (matcher.find()) {
			if (!sounds.has(matcher.group(1))) missing.add(matcher.group(1));
		}
		assertEquals(List.of(), missing, "registered sound events with no root definition in sounds.json");
	}
}

package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

class FirstSeparationAssignmentSourceTest {
	private static final Path BRIEFING = Path.of(
			"src/main/resources/data/hemomancy/advancement/hemomancy/first_separation_briefed.json");
	private static final Path CLAIM = Path.of(
			"src/main/resources/data/hemomancy/advancement/hemomancy/first_separation_reward_claimed.json");
	private static final Path LANGUAGE = Path.of(
			"src/main/resources/assets/hemomancy/lang/en_us.json");

	@Test
	void firstSeparationOwnsBriefingClaimAndInitializedSamplingKit() throws IOException {
		String briefing = read(BRIEFING);
		String claim = read(CLAIM);

		assertContains(briefing, "\"trigger\": \"minecraft:impossible\"");
		assertContains(claim, "\"trigger\": \"minecraft:impossible\"");
	}

	@Test
	void firstSeparationOfferExplainsTheWorkBeforeAcceptance() throws IOException {
		String language = read(LANGUAGE);

		assertContains(language, "\"hemomancy.dialogue.alchemist.option.first_separation_assignment\"");
		assertContains(language, "\"hemomancy.alchemist.first_separation.offer.line1\"");
		assertContains(language, "\"hemomancy.alchemist.first_separation.offer.line2\"");
	}

	private static String read(Path path) throws IOException {
		if (!Files.exists(path)) throw new AssertionError("missing " + path);
		return Files.readString(path).replace("\r\n", "\n");
	}

	private static void assertContains(String text, String expected) {
		if (!text.contains(expected)) throw new AssertionError("missing " + expected);
	}

}

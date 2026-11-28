package com.vincenthuto.hemomancy.common.entity.boss.annetta;

import org.junit.jupiter.api.Test;
import java.io.IOException;

import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class AnnettaCanonSourceTest {
	private AnnettaCanonSourceTest() {}
	@Test
	void allChecksPass() throws IOException {
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");
		String lore = read("src/main/resources/data/hemomancy/books/libersanguinium/cosmic_forces/pages/annetta_knowles.json");
		// Staged scenes hold her facing so the look goals cannot spin her body mid-scene.
		// Peaceful keeps Annetta, so it must keep what rises out of her, or the break and the purge stall.
		// Her boss bar reads the entity name; the main lang file shadows the generated one.
		assertContains(lang, "\"entity.hemomancy.annetta_knowles\": \"Annetta Knowles\"");
		assertNotContains(lang, "she understood what they had smelled in her");
		assertNotContains(lang, "Annetta's breath catches on the shape of the truth");
		assertContains(lore, "never knew she was infected");
		assertContains(lore, "Annetta dies");
	}
	private static void assertContains(String source, String expected) { if (!source.contains(expected)) throw new AssertionError("missing " + expected); }
	private static void assertNotContains(String source, String forbidden) { if (source.contains(forbidden)) throw new AssertionError("unexpected " + forbidden); }
}

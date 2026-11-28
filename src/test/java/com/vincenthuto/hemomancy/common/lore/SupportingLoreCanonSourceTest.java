package com.vincenthuto.hemomancy.common.lore;

import org.junit.jupiter.api.Test;
import java.io.IOException;

import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class SupportingLoreCanonSourceTest {
	private SupportingLoreCanonSourceTest() {}
	@Test
	void allChecksPass() throws IOException {
		String hemorath = read("src/main/resources/data/hemomancy/recipe/memory_weaving/memory_crimson_tithe.json");
		String seraphae = read("src/main/resources/data/hemomancy/recipe/memory_weaving/memory_unclosing_eye.json");
		String paleSilver = read("src/main/resources/data/hemomancy/recipe/pale_silver_ingot.json");
		assertContains(hemorath, "\"animus\":  2");
		assertContains(hemorath, "\"ferric\":  2");
		assertContains(seraphae, "\"lux\":  2");
		assertContains(seraphae, "\"ductilis\":  2");
		assertContains(paleSilver, "hemomancy:consecrated_copper_ingot");
		assertNotContains(paleSilver, "minecraft:iron_ingot");
	}
	private static void assertContains(String source, String expected) { if (!source.contains(expected)) throw new AssertionError("missing " + expected); }
	private static void assertNotContains(String source, String forbidden) { if (source.contains(forbidden)) throw new AssertionError("still contains " + forbidden); }
}

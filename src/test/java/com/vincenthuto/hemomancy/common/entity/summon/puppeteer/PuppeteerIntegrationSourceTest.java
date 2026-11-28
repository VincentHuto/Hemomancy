package com.vincenthuto.hemomancy.common.entity.summon.puppeteer;

import org.junit.jupiter.api.Test;

import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class PuppeteerIntegrationSourceTest {
	@Test
	void puppeteerIntegrationIsWired() throws Exception {
		String vultureTrial = read("src/main/resources/data/hemomancy/recipe/cardinal_rite/puppeteer_trial_veinwing_vulture.json");
		String spitterTrial = read("src/main/resources/data/hemomancy/recipe/cardinal_rite/puppeteer_trial_marrow_spitter.json");
		String hulkTrial = read("src/main/resources/data/hemomancy/recipe/cardinal_rite/puppeteer_trial_gorebound_hulk.json");
		String mnemonistTrial = read("src/main/resources/data/hemomancy/recipe/cardinal_rite/puppeteer_trial_mnemonist_puppet.json");
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");
		String reference = read("docs/HEMOMANCY_REFERENCE.md");
		String loreReference = read("docs/LORE_REFERENCE.md");
		String harbingerWiki = read("wiki/Harbinger-Path.md");
		String mechanicsWiki = read("wiki/Advanced-Mechanics.md");

		assertContains(lang, "skill.hemomancy.skill_skein_transposition.desc");
		assertContains(reference, "Skein Transposition");
		assertContains(reference, "**Follow**, **Guard**, **Hunt**, and **Passive**");
		assertContains(loreReference, "Skein Transposition");
		assertContains(harbingerWiki, "Skein Transposition");
		assertContains(mechanicsWiki, "Skein Transposition");
		assertNotContains(reference, "sneak-use cycles known shapes");
		assertNotContains(mechanicsWiki, "sneak-use cycles learned shapes");
		assertContains(vultureTrial, "\"floor\": \"hemomancy:dominion_lesser\"");
		assertContains(vultureTrial, "\"item\": \"hemomancy:veinwing_harness\"");
		assertContains(spitterTrial, "\"item\": \"hemomancy:marrow_spitter_carriage\"");
		assertContains(hulkTrial, "\"item\": \"hemomancy:gorebound_yoke\"");
		assertContains(mnemonistTrial, "\"item\": \"hemomancy:mnemonist_cradle\"");
		assertContains(mnemonistTrial, "\"consume_medium_on_success\": false");
		assertContains(lang, "tether range");
		assertContains(reference, "Mnemonic Ambergris");
		assertContains(reference, "1 item = 8 thread charge");
	}

	private static void assertContains(String text, String expected) {
		if (!text.contains(expected)) {
			throw new AssertionError("Expected source to contain: " + expected);
		}
	}

	private static void assertNotContains(String text, String unexpected) {
		if (text.contains(unexpected)) {
			throw new AssertionError("Expected source not to contain: " + unexpected);
		}
	}

}

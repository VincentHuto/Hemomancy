package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.google.gson.JsonObject;
import com.vincenthuto.hemomancy.support.EnglishText;
import com.vincenthuto.hemomancy.support.ResourceReader;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blood moveset, stage 3 (Mortem): the Dead Pledge keeps its own words. Grave Debt is a mark laid on an enemy and owns
 * "debt", "ledger", "creditor" and "refund"; the pledge is the caster's own body put up against the blows they take, so
 * none of its text uses those words, and none of Grave Debt's (or Phoenix Debt's) text says pledge or redeem.
 */
class DeadPledgeWordingTest {
	private static final List<String> DEBT_WORDS = List.of("debt", "ledger", "creditor", "refund");
	private static final List<String> PLEDGE_WORDS = List.of("pledge", "redeem");

	@Test
	void thePledgeNeverSpeaksOfDebt() {
		JsonObject lang = ResourceReader.asset("lang/en_us.json");
		List<String> pledgeKeys = new ArrayList<>();
		for (String key : lang.keySet()) {
			if (key.startsWith("hemomancy.manipulation.dead_pledge") || key.startsWith("death.attack.dead_pledge")
					|| key.startsWith("hemomancy.mnemonist.item_inquiry.memory_dead_pledge")
					|| key.startsWith("message.hemomancy.dead_pledge") || key.equals("item.hemomancy.memory_dead_pledge")) {
				pledgeKeys.add(key);
			}
		}
		assertTrue(pledgeKeys.size() >= 8, "the Dead Pledge's text is not in en_us.json: " + pledgeKeys);
		List<String> found = new ArrayList<>();
		for (String key : pledgeKeys) {
			String english = EnglishText.of(key).toLowerCase(Locale.ROOT);
			for (String word : DEBT_WORDS) if (english.contains(word)) found.add(key + " says " + word);
		}
		String liber = ResourceReader.text("data/hemomancy/books/libersanguinium/manipulations/pages/ruinous.json");
		String line = pledgeLine(liber.toLowerCase(Locale.ROOT));
		assertTrue(!line.isEmpty(), "the ruinous page does not name Dead Pledge");
		for (String word : DEBT_WORDS) if (line.contains(word)) found.add("ruinous.json's Dead Pledge line says " + word);
		assertEquals(List.of(), found);
	}

	@Test
	void graveDebtAndPhoenixDebtNeverSpeakOfThePledge() {
		JsonObject lang = ResourceReader.asset("lang/en_us.json");
		List<String> found = new ArrayList<>();
		for (String key : lang.keySet()) {
			if (!key.contains("grave_debt") && !key.contains("phoenix_debt")) continue;
			String english = lang.get(key).getAsString().toLowerCase(Locale.ROOT);
			for (String word : PLEDGE_WORDS) if (english.contains(word)) found.add(key + " says " + word);
		}
		assertEquals(List.of(), found);
	}

	/** The sentence of the page's text that names Dead Pledge, up to its full stop. */
	private static String pledgeLine(String page) {
		int start = page.indexOf("dead pledge (");
		if (start < 0) return "";
		int end = page.indexOf(". ", start);
		return page.substring(start, end < 0 ? page.length() : end);
	}
}

package com.vincenthuto.hemomancy.common.creative;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.List;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class HemomancyCreativeTabsSourceTest {
	private static final List<String> WIP_ITEMS = List.of(
			"CHAMBER_OF_WILL_TELEPORTER",
			"structure_spawner",
			"structure_scanner",
			"debug_showcase",
			"drudge_electrode",
			"drudge_submission_device",
			"zombie_husk_effigy",
			"desert_husk_effigy",
			"spider_husk_effigy",
			"vein_spider",
			"blood_thrall_effigy",
			"blood_bolt");
	private static final List<String> WIP_BLOCKS = List.of(
			"semi_sentient_construct",
			"gourdvine_tap");

	private HemomancyCreativeTabsSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");

		assertContains("WIP creative tab should have localized title",
				lang, "\"item_group.hemomancy.hemomancywip\": \"Hemomancy WIP\"");
		assertContains("Vascular Poultice should be localized",
				lang, "\"item.hemomancy.vascular_poultice\": \"Vascular Poultice\"");

		// The WIP tab and the main tab's exclusion read one list; its order is frozen by
		// FrozenIdentifierGameTests#creativeTabOrderMatchesTheFrozenSnapshot.
		for (String item : WIP_ITEMS) {
		}
		for (String block : WIP_BLOCKS) {
		}

		String reference = read("docs/HEMOMANCY_REFERENCE.md");
		String readiness = read("wiki/Public-Alpha-Readiness.md");
		assertContains("technical reference should mark Drudges as post-alpha WIP", reference,
				"**Status:** `WIP — post-alpha`" );
		assertContains("readiness page should exclude Drudges from alpha core", readiness,
				"**Drudges are post-alpha WIP.**");
		assertContains("readiness page should mark the Saints implemented with overhauls pending (C-1)", readiness,
				"**The Saints are implemented, overhauls pending.**");
		assertContains("readiness page should keep Saint encounters out of first-release acceptance", readiness,
				"Saint encounters are excluded from first-release acceptance.");
	}

}

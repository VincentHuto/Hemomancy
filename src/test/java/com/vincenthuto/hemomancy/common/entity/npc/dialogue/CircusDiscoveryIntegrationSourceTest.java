package com.vincenthuto.hemomancy.common.entity.npc.dialogue;

import org.junit.jupiter.api.Test;
import java.io.IOException;

import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class CircusDiscoveryIntegrationSourceTest {

	private CircusDiscoveryIntegrationSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {

		assertContains(read("src/main/resources/data/hemomancy/tags/worldgen/structure/circus_waybill_targets.json"),
				"hemomancy:circus_pavilion");
		assertContains(read("src/main/resources/assets/hemomancy/models/item/circus_waybill.json"),
				"hemomancy:item/blood_structure_hint");
	}

	private static void assertContains(String text, String expected) {
		if (!text.contains(expected)) throw new AssertionError("Missing " + expected);
	}
}

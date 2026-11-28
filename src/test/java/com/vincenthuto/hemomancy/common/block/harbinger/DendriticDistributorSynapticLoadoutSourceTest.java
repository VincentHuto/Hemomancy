package com.vincenthuto.hemomancy.common.block.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class DendriticDistributorSynapticLoadoutSourceTest {

	private DendriticDistributorSynapticLoadoutSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String recipe = read("src/main/resources/data/hemomancy/recipe/cardinal_rite/working/dendritic_distributor.json");
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");

		assertContains("Distributor recipe is Degree 5", recipe, "\"required_degree\": 5");
		assertContains("synaptic skill has lang description", lang, "\"skill.hemomancy.skill_synaptic_memory.desc\"");
		// The radial's pool (2026-11-27): what the Reliquary can equip, counted against its slots.
	}
}

package com.vincenthuto.hemomancy.common.entity.summon;

import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerSummonDefinition;
import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerSummonDefinitions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

class PuppeteerSummonStructureTest {
	private static final List<String> BODIES = List.of("CinderBellows", "GoreboundHulk", "MarrowSpitter",
			"MnemonistPuppet", "RingmasterPattern", "SanguineHound", "ScarletMummer", "VeinwingVulture");

	@Test
	void everyDefinitionHasExactlyOneBodyMapping() throws IOException {
		for (PuppeteerSummonDefinition definition : PuppeteerSummonDefinitions.all()) {
			String constant = definition.name().toUpperCase(Locale.ROOT);
		}
	}

	@Test
	void bodiesShareSyncedBindingStateAndDefinitionStats() throws IOException {
		for (String body : BODIES) {
		}
	}

}

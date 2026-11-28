package com.vincenthuto.hemomancy.common.entity;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class MyelinBorerClimbingSourceTest {

	@Test
	void tagListsTheNetworkBlocks() throws IOException {
		String tag = read("src/main/resources/data/hemomancy/tags/block/cortical_crawlable.json");
		for (String id : new String[] { "hemomancy:nerve_fiber", "hemomancy:nerve_bundle",
				"hemomancy:synaptic_node" }) {
			assertTrue(tag.contains(id), "the Borer rides the whole network, including " + id);
		}
	}

}

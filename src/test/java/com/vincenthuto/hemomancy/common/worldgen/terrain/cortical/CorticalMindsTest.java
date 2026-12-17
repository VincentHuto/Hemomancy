package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

class CorticalMindsTest {
	@Test
	void nearest_wins() {
		List<CorticalMinds.Mind> minds = List.of(new CorticalMinds.Mind(0, 0), new CorticalMinds.Mind(700, 0),
				new CorticalMinds.Mind(2000, 0));
		assertEquals(new CorticalMinds.Mind(700, 0), CorticalMinds.nearest(minds, 400, 0, 1280));
		assertNull(CorticalMinds.nearest(minds, 400, 0, 100), "no Mind within reach");
		assertNull(CorticalMinds.nearest(List.of(), 400, 0, 1280));
	}
}

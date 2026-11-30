package com.vincenthuto.hemomancy.client.render.world.scarcarve;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ScarCarveStrokeTest {
	@Test
	void fastDragConnectsEachConfirmedStepInOrder() {
		ScarCarveStroke stroke = new ScarCarveStroke();
		stroke.record(19, -1L);
		stroke.record(0, -1L);
		long confirmed = 1L << 19 | 1L << 10 | 1L << 9 | 1L;
		assertTrue(stroke.connects(19, 10, confirmed));
		assertTrue(stroke.connects(10, 9, confirmed));
		assertTrue(stroke.connects(9, 0, confirmed));
		assertFalse(stroke.connects(19, 10, confirmed & ~(1L << 10)));
	}

	@Test
	void liftingTheBladeBreaksTheStrokeEvenAcrossAdjacentCells() {
		ScarCarveStroke stroke = new ScarCarveStroke();
		stroke.record(10, -1L);
		stroke.lift();
		stroke.record(11, -1L);
		assertFalse(stroke.connects(10, 11, 3L << 10));
	}

	@Test
	void aStrayPassDoesNotJoinACellCarvedInALaterLayer() {
		ScarCarveStroke stroke = new ScarCarveStroke();
		long firstLayer = 1L << 10;
		stroke.record(10, firstLayer);
		stroke.record(11, firstLayer);
		stroke.lift();
		long bothLayers = firstLayer | 1L << 11;
		stroke.record(11, bothLayers);
		assertFalse(stroke.connects(10, 11, bothLayers));
	}

	@Test
	void anUnobservedScarUsesTheStencilWithoutCuttingAcrossAnElbow() {
		ScarCarveStroke stroke = new ScarCarveStroke();
		long confirmed = 1L << 9 | 1L << 10 | 1L << 18;
		assertTrue(stroke.connects(9, 10, confirmed));
		assertTrue(stroke.connects(10, 18, confirmed));
		assertFalse(stroke.connects(9, 18, confirmed));
		assertTrue(stroke.connects(9, 18, confirmed & ~(1L << 10)));
	}
}

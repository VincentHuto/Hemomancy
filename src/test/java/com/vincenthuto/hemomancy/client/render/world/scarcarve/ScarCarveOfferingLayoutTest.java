package com.vincenthuto.hemomancy.client.render.world.scarcarve;

import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

final class ScarCarveOfferingLayoutTest {
	@Test
	void assignsTheEndsFirstAndTheCrownNextWhenThereIsAMiddle() {
		assertArrayEquals(new int[] {0, 1}, slots(2));
		assertArrayEquals(new int[] {0, 2, 1}, slots(3));
		assertArrayEquals(new int[] {0, 3, 1, 2}, slots(4));
		assertArrayEquals(new int[] {0, 4, 2, 1, 3}, slots(5));
		assertEquals(0.0D, ScarCarveOfferingLayout.angle(1, 1));
	}

	@Test
	void equalAnglesEvenlyDivideTheWholeArcAtEveryCount() {
		double left = ScarCarveOfferingLayout.angle(1, 2);
		double right = ScarCarveOfferingLayout.angle(2, 2);
		assertEquals(-left, right);
		for (int count = 2; count <= 12; count++) {
			int size = count;
			double[] angles = IntStream.rangeClosed(1, size)
					.mapToDouble(layer -> ScarCarveOfferingLayout.angle(layer, size)).sorted().toArray();
			for (int i = 0; i < size; i++) {
				assertEquals(left + (right - left) * i / (size - 1), angles[i], 1.0E-10D);
			}
		}
	}

	private static int[] slots(int count) {
		return IntStream.rangeClosed(1, count).map(layer -> ScarCarveOfferingLayout.slot(layer, count)).toArray();
	}
}

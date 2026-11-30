package com.vincenthuto.hemomancy.common.recipe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class ScarLayersTest {
	private static byte[][] twoRows() {
		byte[][] grid = new byte[8][8];
		for (int col = 0; col < 8; col++) {
			grid[0][col] = 1;
			grid[7][col] = 2;
		}
		return grid;
	}

	@Test
	void masksSplitTheGridByLayer() {
		ScarLayers layers = ScarLayers.of(twoRows());
		assertEquals(0xFFL, layers.mask(1));
		assertEquals(0xFFL << 56, layers.mask(2));
		assertEquals(2, layers.count());
	}

	@Test
	void unionIsEveryCutCell() {
		byte[][] union = ScarLayers.of(twoRows()).union();
		assertEquals(1, union[0][0]);
		assertEquals(1, union[7][0]);
		assertEquals(0, union[3][3]);
	}

	@Test
	void layerAtReadsRowMajor() {
		ScarLayers layers = ScarLayers.of(twoRows());
		assertEquals(2, layers.layerAt(56));
		assertEquals(1, layers.layerAt(7));
		assertEquals(0, layers.layerAt(8));
	}

	@Test
	void rejectsNonEightByEight() {
		assertThrows(IllegalArgumentException.class, () -> ScarLayers.of(new byte[7][8]));
		byte[][] wide = twoRows();
		wide[3] = new byte[9];
		assertThrows(IllegalArgumentException.class, () -> ScarLayers.of(wide));
	}

	@Test
	void rejectsASkippedLayerNumber() {
		byte[][] grid = new byte[8][8];
		grid[0][0] = 1;
		grid[1][1] = 3;
		assertThrows(IllegalArgumentException.class, () -> ScarLayers.of(grid));
	}

	@Test
	void rejectsANegativeCell() {
		byte[][] grid = twoRows();
		grid[4][4] = -1;
		assertThrows(IllegalArgumentException.class, () -> ScarLayers.of(grid));
	}
}

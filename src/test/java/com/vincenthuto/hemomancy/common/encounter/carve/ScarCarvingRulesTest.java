package com.vincenthuto.hemomancy.common.encounter.carve;

import com.vincenthuto.hemomancy.common.recipe.ScarLayers;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ScarCarvingRulesTest {
	private static final int TEMPER = 0xFF33AA66;

	@Test
	void layerOneTakesTheTemperColour() {
		for (int count = 2; count <= 4; count++) {
			assertEquals(TEMPER, ScarCarvingRules.tint(1, count, TEMPER));
		}
		assertEquals(TEMPER, ScarCarvingRules.tint(1, 2, TEMPER & 0x00FFFFFF), "the tint is opaque");
	}

	@Test
	void theLastLayerIsTheCatalystTintAtEveryTier() {
		int two = ScarCarvingRules.tint(2, 2, TEMPER);
		assertEquals(two, ScarCarvingRules.tint(3, 3, TEMPER));
		assertEquals(two, ScarCarvingRules.tint(4, 4, TEMPER));
		assertNotEquals(two, ScarCarvingRules.tint(2, 3, TEMPER), "a middle layer is not the catalyst");
	}

	@Test
	void everyLayerOfATierThreeScarIsDistinct() {
		int[] tints = new int[4];
		for (int layer = 1; layer <= 4; layer++) {
			tints[layer - 1] = ScarCarvingRules.tint(layer, 4, TEMPER);
			for (int earlier = 0; earlier < layer - 1; earlier++) {
				assertNotEquals(tints[earlier], tints[layer - 1], "layers " + (earlier + 1) + " and " + layer);
			}
		}
	}

	// ── The blade ────────────────────────────────────────────────────────────

	@Test
	void tipIsCentredAtTheOpeningLook() {
		assertArrayEquals(new float[] {0.5F, 0.5F}, ScarCarvingRules.tip(90.0F, 10.0F, 90.0F, 10.0F), 1.0E-6F);
	}

	@Test
	void tipClampsAtTheWindowEdge() {
		assertEquals(1.0F, ScarCarvingRules.tip(90.0F, 10.0F, 150.0F, 10.0F)[0], 1.0E-6F);
		assertEquals(0.0F, ScarCarvingRules.tip(90.0F, 10.0F, 30.0F, 10.0F)[0], 1.0E-6F);
		assertEquals(0.0F, ScarCarvingRules.tip(90.0F, 10.0F, 90.0F, -80.0F)[1], 1.0E-6F);
		assertEquals(1.0F, ScarCarvingRules.tip(90.0F, 10.0F, 90.0F, 80.0F)[1], 1.0E-6F);
	}

	@Test
	void tipWrapsAcrossTheYawSeam() {
		assertEquals(0.5F + 2 / 40F, ScarCarvingRules.tip(179.0F, 0.0F, -179.0F, 0.0F)[0], 1.0E-5F);
		assertEquals(0.5F - 2 / 40F, ScarCarvingRules.tip(-179.0F, 0.0F, 179.0F, 0.0F)[0], 1.0E-5F);
	}

	@Test
	void cellMapsCorners() {
		assertEquals(0, ScarCarvingRules.cell(0.0F, 0.0F));
		assertEquals(63, ScarCarvingRules.cell(0.999F, 0.999F));
		assertEquals(63, ScarCarvingRules.cell(1.0F, 1.0F));
		assertEquals(7, ScarCarvingRules.cell(1.0F, 0.0F), "u is the column");
		assertEquals(56, ScarCarvingRules.cell(0.0F, 1.0F), "v is the row");
	}

	@Test
	void strokeFillsADiagonal() {
		long diagonal = ScarCarvingRules.stroke(0, 63);
		assertEquals(8, Long.bitCount(diagonal));
		for (int i = 0; i < 8; i++) assertTrue((diagonal & (1L << (i * 9))) != 0L, "cell " + i * 9);
	}

	@Test
	void strokeFillsARowEitherWay() {
		long row = 0xFFL << 16;
		assertEquals(row, ScarCarvingRules.stroke(16, 23));
		assertEquals(row, ScarCarvingRules.stroke(23, 16));
	}

	@Test
	void strokeLeavesNoGapsOnASteepLine() {
		long line = ScarCarvingRules.stroke(0, 57);
		assertEquals(8, Long.bitCount(line), "one cell per row");
		for (int row = 0; row < 8; row++) assertTrue((line & (0xFFL << (row * 8))) != 0L, "row " + row);
	}

	@Test
	void strokeOfOneCellIsThatCell() {
		assertEquals(1L << 9, ScarCarvingRules.stroke(9, 9));
	}

	/** Row 0: cells 0 and 1 are layer 1, cell 2 is layer 2, cell 3 is uncut ground. */
	private static ScarLayers twoLayers() {
		byte[][] grid = new byte[8][8];
		grid[0][0] = 1;
		grid[0][1] = 1;
		grid[0][2] = 2;
		return ScarLayers.of(grid);
	}

	@Test
	void classifyTellsCutAlreadyAndStray() {
		ScarLayers layers = twoLayers();
		assertEquals(ScarCarvingRules.Cut.CUT, ScarCarvingRules.classify(layers, 1, 0L, 0));
		assertEquals(ScarCarvingRules.Cut.ALREADY, ScarCarvingRules.classify(layers, 1, 1L, 0));
		assertEquals(ScarCarvingRules.Cut.STRAY, ScarCarvingRules.classify(layers, 1, 0L, 2), "a later layer's cell");
		assertEquals(ScarCarvingRules.Cut.STRAY, ScarCarvingRules.classify(layers, 1, 0L, 3), "uncut ground");
		assertEquals(ScarCarvingRules.Cut.CUT, ScarCarvingRules.classify(layers, 2, 0L, 2));
		assertEquals(ScarCarvingRules.Cut.ALREADY, ScarCarvingRules.classify(layers, 2, 0L, 0), "a finished layer's cell");
		assertEquals(ScarCarvingRules.Cut.STRAY, ScarCarvingRules.classify(layers, 2, 0L, 3));
	}

	@Test
	void closedNeedsEveryCellOfTheLayer() {
		ScarLayers layers = twoLayers();
		assertFalse(ScarCarvingRules.closed(layers, 1, 0L));
		assertFalse(ScarCarvingRules.closed(layers, 1, 1L), "one of two");
		assertTrue(ScarCarvingRules.closed(layers, 1, 0b11L));
		assertTrue(ScarCarvingRules.closed(layers, 1, 0b111L | (1L << 40)), "extra cells do not matter");
		assertFalse(ScarCarvingRules.closed(layers, 2, 0b11L), "layer 2 is its own");
		assertTrue(ScarCarvingRules.closed(layers, 2, 0b100L));
		assertFalse(ScarCarvingRules.closed(layers, 3, -1L), "a layer with no cells never closes");
	}

	@Test
	void tierPricesMatchTheDesign() {
		double brazier = 50.0D;
		assertEquals(150.0D, 2 * (brazier + ScarCarvingRules.LAYER_BLOOD), 1.0E-9);
		assertEquals(225.0D, 3 * (brazier + ScarCarvingRules.LAYER_BLOOD), 1.0E-9);
		assertEquals(300.0D, 4 * (brazier + ScarCarvingRules.LAYER_BLOOD), 1.0E-9);
	}
}

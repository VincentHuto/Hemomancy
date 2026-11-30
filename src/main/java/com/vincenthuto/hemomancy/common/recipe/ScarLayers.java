package com.vincenthuto.hemomancy.common.recipe;

/**
 * A scar's layered pattern: one 8x8 grid whose cells hold 0 (uncut ground) or the 1-based number of the layer that
 * cuts them. Layers are numbered 1 to {@code count} with no gaps. Pure, so the carve rules and the data test read it
 * without Minecraft.
 */
public record ScarLayers(byte[][] grid, int count) {
	public static final int SIZE = 8;

	/**
	 * Reads a layered grid. Throws when it is not 8x8, holds a negative cell, or skips a layer number below its highest.
	 */
	public static ScarLayers of(byte[][] grid) {
		if (grid == null || grid.length != SIZE) {
			throw new IllegalArgumentException("scar pattern must have " + SIZE + " rows, found "
					+ (grid == null ? 0 : grid.length));
		}
		byte[][] copy = new byte[SIZE][];
		int max = 0;
		for (int row = 0; row < SIZE; row++) {
			if (grid[row] == null || grid[row].length != SIZE) {
				throw new IllegalArgumentException("scar pattern row " + row + " must have " + SIZE + " cells, found "
						+ (grid[row] == null ? 0 : grid[row].length));
			}
			copy[row] = grid[row].clone();
			for (int col = 0; col < SIZE; col++) {
				int value = copy[row][col];
				if (value < 0) {
					throw new IllegalArgumentException("scar pattern cell " + row + "," + col + " is negative");
				}
				max = Math.max(max, value);
			}
		}
		boolean[] seen = new boolean[max + 1];
		for (byte[] row : copy) {
			for (byte value : row) {
				seen[value] = true;
			}
		}
		for (int layer = 1; layer <= max; layer++) {
			if (!seen[layer]) {
				throw new IllegalArgumentException("scar pattern skips layer " + layer + " of " + max);
			}
		}
		return new ScarLayers(copy, max);
	}

	/** The layer that cuts this cell ({@code row * 8 + col}), or 0 for uncut ground. */
	public int layerAt(int cell) {
		return grid[cell / SIZE][cell % SIZE];
	}

	/** One bit per cell of the given 1-based layer, bit {@code row * 8 + col}. */
	public long mask(int layer) {
		long mask = 0L;
		for (int cell = 0; cell < SIZE * SIZE; cell++) {
			if (layerAt(cell) == layer) {
				mask |= 1L << cell;
			}
		}
		return mask;
	}

	/** A fresh 0/1 grid of every layer's cells: the whole pattern as the readers show it. */
	public byte[][] union() {
		byte[][] union = new byte[SIZE][SIZE];
		for (int row = 0; row < SIZE; row++) {
			for (int col = 0; col < SIZE; col++) {
				union[row][col] = (byte) (grid[row][col] > 0 ? 1 : 0);
			}
		}
		return union;
	}

	/** A fresh copy of the layered grid. */
	public byte[][] copyGrid() {
		byte[][] copy = new byte[SIZE][];
		for (int row = 0; row < SIZE; row++) {
			copy[row] = grid[row].clone();
		}
		return copy;
	}
}

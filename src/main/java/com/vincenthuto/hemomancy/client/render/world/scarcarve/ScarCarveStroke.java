package com.vincenthuto.hemomancy.client.render.world.scarcarve;

import java.util.Arrays;

import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarvingRules;
import com.vincenthuto.hemomancy.common.recipe.ScarLayers;

/** Records the direction of each blade pass. The server's mask still decides which cuts are visible. */
final class ScarCarveStroke {
	private static final int SIZE = ScarLayers.SIZE;

	private final long[] links = new long[SIZE * SIZE];
	private long seen;
	private int last = -1;

	void record(int cell, long cuttable) {
		if (last == cell) return;
		if (last < 0) {
			mark(cell, cuttable);
		} else {
			ScarCarvingRules.stroke(last, cell, next -> mark(next, cuttable));
		}
	}

	private void mark(int cell, long cuttable) {
		seen |= 1L << cell;
		if (last >= 0 && last != cell && (cuttable & (1L << last)) != 0L && (cuttable & (1L << cell)) != 0L) {
			links[last] |= 1L << cell;
			links[cell] |= 1L << last;
		}
		last = cell;
	}

	void lift() {
		last = -1;
	}

	void clear() {
		lift();
		seen = 0L;
		Arrays.fill(links, 0L);
	}

	boolean connects(int from, int to, long confirmed) {
		long pair = (1L << from) | (1L << to);
		if ((confirmed & pair) != pair || from == to) return false;
		if ((links[from] & (1L << to)) != 0L) return true;
		if ((seen & pair) == pair) return false;

		// A confirmed cell can arrive without a local sample. Use the stencil's neighbours in that case.
		int fromRow = from / SIZE, fromCol = from % SIZE;
		int toRow = to / SIZE, toCol = to % SIZE;
		int rows = Math.abs(fromRow - toRow), columns = Math.abs(fromCol - toCol);
		if (rows > 1 || columns > 1) return false;
		if (rows == 0 || columns == 0) return true;

		long corners = (1L << (fromRow * SIZE + toCol)) | (1L << (toRow * SIZE + fromCol));
		return (confirmed & corners) == 0L;
	}
}

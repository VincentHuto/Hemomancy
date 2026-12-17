package com.vincenthuto.hemomancy.client.render.world.smog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure planning for the smog boiling off Phlegethontic ichor: open ichor surfaces are gathered into cells and each cell
 * becomes a low, wide patch hugging the pool; a falling run becomes a tall, narrow column clinging to the fall. Every
 * number lives here.
 */
public final class IchorSmogPatches {
	/** Pool cells are this many blocks square; neighbours overlap, so a lake reads as one smog, a puddle as a wisp. */
	public static final int POOL_CELL = 10;
	/** Fall cells: this many blocks square and this many tall. */
	public static final int FALL_CELL = 4, FALL_STACK = 16;
	/** A pool cell needs this many open surface blocks to smoke; a fall cell this many falling blocks. */
	public static final int MIN_POOL_BLOCKS = 3, MIN_FALL_BLOCKS = 4;
	/**
	 * The most a pool's smog stands over its surface (blocks; a small pool's stands lower, down to
	 * {@link #POOL_LOW_SHARE} of it), how far its box reaches below the surface, and the least half-width. It is a
	 * low haze on the blood, never a column.
	 */
	public static final double POOL_SMOG_HEIGHT = 1.5D, POOL_LOW_SHARE = 0.7D, POOL_SINK = 0.5D,
			MIN_POOL_HALF_WIDTH = 4.5D;
	/** A fall's column: its half-width, and how far it reaches past the fall's ends. */
	public static final double FALL_HALF_WIDTH = 3.0D, FALL_OVERHANG = 2.5D;
	/** How far round the camera ichor is looked for, and how often (ticks). */
	public static final int SCAN_RADIUS = 56, SCAN_HEIGHT = 40, SCAN_INTERVAL = 20;
	/** The most patches drawn at once (the shader's matrix slots). */
	public static final int DRAW_CAP = 40;

	public enum Kind {
		POOL, FALL
	}

	/** One patch: centre, half-extents, the surface height it boils off, and a seed. */
	public record Patch(Kind kind, double x, double y, double z, double rx, double ry, double rz, double surface, long key) {
		public double largest() {
			return Math.max(rx, Math.max(ry, rz));
		}
	}

	private IchorSmogPatches() {
	}

	/** Gathers open surface blocks ({x, y, z}, y the ichor block) and falling blocks into patches. */
	public static List<Patch> plan(List<int[]> surface, List<int[]> falling) {
		List<Patch> patches = new ArrayList<>();
		Map<Long, double[]> pools = new HashMap<>();
		for (int[] b : surface) {
			long key = key(Math.floorDiv(b[0], POOL_CELL), 0, Math.floorDiv(b[2], POOL_CELL));
			// count, sum x, sum z, max y, min x, max x, min z, max z
			double[] cell = pools.computeIfAbsent(key, k -> new double[] { 0, 0, 0, -1e9, 1e9, -1e9, 1e9, -1e9 });
			cell[0]++;
			cell[1] += b[0] + 0.5D;
			cell[2] += b[2] + 0.5D;
			cell[3] = Math.max(cell[3], b[1]);
			cell[4] = Math.min(cell[4], b[0]);
			cell[5] = Math.max(cell[5], b[0] + 1);
			cell[6] = Math.min(cell[6], b[2]);
			cell[7] = Math.max(cell[7], b[2] + 1);
		}
		for (Map.Entry<Long, double[]> e : pools.entrySet()) {
			double[] c = e.getValue();
			if (c[0] < MIN_POOL_BLOCKS) continue;
			double top = c[3] + 1.0D;
			double rx = Math.max(MIN_POOL_HALF_WIDTH, (c[5] - c[4]) * 0.5D + 2.5D);
			double rz = Math.max(MIN_POOL_HALF_WIDTH, (c[7] - c[6]) * 0.5D + 2.5D);
			// A small pool smokes lower than a lake. The box runs from a little under the surface to the smog's top,
			// which the shader reads back as centre + half-height - surface.
			double height = POOL_SMOG_HEIGHT * (POOL_LOW_SHARE + (1.0D - POOL_LOW_SHARE) * Math.min(1.0D, c[0] / 40.0D));
			double ry = (height + POOL_SINK) * 0.5D;
			patches.add(new Patch(Kind.POOL, c[1] / c[0], top - POOL_SINK + ry, c[2] / c[0], rx, ry, rz, top, e.getKey()));
		}
		Map<Long, double[]> falls = new HashMap<>();
		for (int[] b : falling) {
			long key = key(Math.floorDiv(b[0], FALL_CELL), Math.floorDiv(b[1], FALL_STACK), Math.floorDiv(b[2], FALL_CELL));
			// count, sum x, sum z, min y, max y
			double[] cell = falls.computeIfAbsent(key, k -> new double[] { 0, 0, 0, 1e9, -1e9 });
			cell[0]++;
			cell[1] += b[0] + 0.5D;
			cell[2] += b[2] + 0.5D;
			cell[3] = Math.min(cell[3], b[1]);
			cell[4] = Math.max(cell[4], b[1] + 1);
		}
		for (Map.Entry<Long, double[]> e : falls.entrySet()) {
			double[] c = e.getValue();
			if (c[0] < MIN_FALL_BLOCKS) continue;
			double half = (c[4] - c[3]) * 0.5D + FALL_OVERHANG;
			patches.add(new Patch(Kind.FALL, c[1] / c[0], (c[3] + c[4]) * 0.5D, c[2] / c[0], FALL_HALF_WIDTH, half,
					FALL_HALF_WIDTH, c[3], e.getKey() ^ 0x5F17L));
		}
		return patches;
	}

	private static long key(int x, int y, int z) {
		return ((long) x & 0x1FFFFFL) << 42 | ((long) y & 0x1FFFFFL) << 21 | ((long) z & 0x1FFFFFL);
	}
}

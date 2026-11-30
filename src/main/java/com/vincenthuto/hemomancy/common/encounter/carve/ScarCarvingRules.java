package com.vincenthuto.hemomancy.common.encounter.carve;

import java.util.function.IntConsumer;

import javax.annotation.Nullable;

import com.vincenthuto.hemomancy.common.recipe.ScarLayers;
import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * The numbers and pure rules of carving a Cerebral Scar in the Chamber. Every number is a first value for play.
 */
public final class ScarCarvingRules {
	/** A layer cut on a Sanguine Formation: clotted crimson. */
	public static final int FORMATION_TINT = 0xFF8A1424;
	/** The tier-3 layer whose offering is authored per scar: vivianite blue. */
	public static final int AUTHORED_TINT = 0xFF5F7FA8;
	/** The last layer, cut on the scar's catalyst: bone. */
	public static final int CATALYST_TINT = 0xFFD8C9A3;

	/** The Degree a player must have reached to carve. */
	public static final int DEGREE = 4;
	/** The scar tier that asks for Deep Inscription. */
	public static final int DEEP_INSCRIPTION_TIER = 3;

	/** Paid when a layer closes, beside the 50 mL that lit its Brazier. */
	public static final double LAYER_BLOOD = 25.0D;
	/** Paid for each cell cut outside the current layer's shape; Sanguine Reserve's floor holds against it. */
	public static final double STRAY_BLOOD = 5.0D;
	/** Scalpel wear when a layer closes. */
	public static final int LAYER_DURABILITY = 2;
	/** Scalpel wear for each stray cell. */
	public static final int STRAY_DURABILITY = 1;
	/** Held use aimed at the crack before the cut opens: a second and a half. */
	public static final int OPEN_TICKS = 30;
	/** How long a stray cut stays open before it closes over. */
	public static final int STRAY_CLOSE_TICKS = 20;
	/** How often a closed layer waiting on its offering or its blood looks again. */
	public static final int CLOSE_RETRY_TICKS = 5;

	/** The whole window of yaw the blade's tip spans, centred on the look at opening. */
	public static final float YAW_SPAN = 40.0F;
	/** The whole window of pitch the blade's tip spans, centred on the look at opening. */
	public static final float PITCH_SPAN = 40.0F;

	private static final int SIZE = ScarLayers.SIZE;

	private ScarCarvingRules() {}

	/**
	 * Layer tint, opaque ARGB: layer 1 takes the Temper's colour, the last layer the catalyst's, and the layers between
	 * them the Formation's then the authored offering's.
	 */
	public static int tint(int layer, int layerCount, int temperColor) {
		if (layer <= 1) return 0xFF000000 | (temperColor & 0x00FFFFFF);
		if (layer >= layerCount) return CATALYST_TINT;
		return layer == 2 ? FORMATION_TINT : AUTHORED_TINT;
	}

	/**
	 * Where the blade's tip lies on the grid, {u, v} in 0..1: the look at opening is the centre, turning right moves it
	 * right and looking down moves it down. Clamped at the window's edge; the yaw is wrapped across the seam.
	 */
	public static float[] tip(float yaw0, float pitch0, float yaw, float pitch) {
		float u = 0.5F + wrapDegrees(yaw - yaw0) / YAW_SPAN;
		float v = 0.5F + (pitch - pitch0) / PITCH_SPAN;
		return new float[] {HemoEasing.clamp01(u), HemoEasing.clamp01(v)};
	}

	/** The grid cell under a tip, {@code row * 8 + col}; the far edges belong to the last row and column. */
	public static int cell(float u, float v) {
		int col = Math.min(SIZE - 1, Math.max(0, (int) Math.floor(u * SIZE)));
		int row = Math.min(SIZE - 1, Math.max(0, (int) Math.floor(v * SIZE)));
		return row * SIZE + col;
	}

	/** Every cell on the straight line between two cells, both ends included, one bit per cell. */
	public static long stroke(int fromCell, int toCell) {
		return stroke(fromCell, toCell, null);
	}

	/** The same stroke mask, with its cells also visited in drag order. */
	public static long stroke(int fromCell, int toCell, @Nullable IntConsumer visit) {
		int r0 = fromCell / SIZE, c0 = fromCell % SIZE;
		int r1 = toCell / SIZE, c1 = toCell % SIZE;
		int dr = Math.abs(r1 - r0), dc = Math.abs(c1 - c0);
		int sr = r0 < r1 ? 1 : -1, sc = c0 < c1 ? 1 : -1;
		int err = dc - dr;
		long cells = 0L;
		while (true) {
			int cell = r0 * SIZE + c0;
			cells |= 1L << cell;
			if (visit != null) visit.accept(cell);
			if (r0 == r1 && c0 == c1) return cells;
			int twice = 2 * err;
			if (twice > -dr) {
				err -= dr;
				c0 += sc;
			}
			if (twice < dc) {
				err += dc;
				r0 += sr;
			}
		}
	}

	/** What the blade does to a cell of a carve on {@code layer}. */
	public enum Cut {
		/** A cell of the current layer, newly opened. */
		CUT,
		/** A cell already open: of the current layer, or of a finished one. */
		ALREADY,
		/** Uncut ground or a later layer's cell: it bleeds and closes. */
		STRAY
	}

	public static Cut classify(ScarLayers layers, int layer, long opened, int cell) {
		int at = layers.layerAt(cell);
		if (at == layer) return (opened & (1L << cell)) != 0L ? Cut.ALREADY : Cut.CUT;
		if (at > 0 && at < layer) return Cut.ALREADY;
		return Cut.STRAY;
	}

	/** Whether every cell of the layer is open. */
	public static boolean closed(ScarLayers layers, int layer, long opened) {
		long mask = layers.mask(layer);
		return mask != 0L && (mask & ~opened) == 0L;
	}

	private static float wrapDegrees(float degrees) {
		float wrapped = degrees % 360.0F;
		if (wrapped >= 180.0F) wrapped -= 360.0F;
		if (wrapped < -180.0F) wrapped += 360.0F;
		return wrapped;
	}
}

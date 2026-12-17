package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * The Cortical Storm's numbers (design 2026-12-08, revision 2: cloud banks, not a shell): how far the storm reaches,
 * how often it strikes, the beats of a strike, and its flashes. Where the banks hang is {@link CorticalCloudBanks}.
 *
 * <p>Minecraft-free and deterministic like {@link CorticalArchipelagoPlan}.
 */
public final class CorticalStormRules {
	/** Full storm within FULL_RANGE of the axis, none beyond FADE_RANGE; the server names a Mind within SYNC_RANGE. */
	public static final int FULL_RANGE = 900, FADE_RANGE = 1200, SYNC_RANGE = 1280, SYNC_INTERVAL = 40;
	/** A scan with a node in range strikes one time in STRIKE_ONE_IN; the return node is within PAIR_RANGE. */
	public static final int STRIKE_ONE_IN = 5, PAIR_RANGE = 128;
	public static final int FLASH_TICKS = 14, MAX_FLASHES = 8;
	/** The bounce's beats, in ticks from the leader: the entry flash, the hops through banks, the return, the arc. */
	public static final int ENTRY_FLASH_TICK = 2, HOP_FROM_TICK = 3, RETURN_TICK = 9, NERVE_ARC_TICK = 11;
	/** How many banks the light hops through after the first, at most. */
	public static final int MAX_HOPS = 2;
	/**
	 * The client's own sheet flashes and bank-to-bank bolts: a sheet every 3 to 9 seconds, a bolt about every 16, so
	 * the storm glows now and then rather than beating (owner, 2026-12-09).
	 */
	public static final int SHEET_MIN_TICKS = 60, SHEET_MAX_TICKS = 180, CLOUD_BOLT_TICKS = 320;
	/** How far terrain fog closes deep inside a bank. */
	public static final float INSIDE_FOG_FAR = 24.0F;
	/** A bank's own reach at which the fog begins to close, and where it is fully closed. */
	public static final double FOG_FROM_REACH = 0.85D, FOG_FULL_REACH = 0.45D;

	private CorticalStormRules() {
	}

	/** 1 within FULL_RANGE of the axis, easing to 0 at FADE_RANGE. */
	public static float presence(double horizontalDistance) {
		double t = (horizontalDistance - FULL_RANGE) / (double) (FADE_RANGE - FULL_RANGE);
		return (float) (1.0D - HemoEasing.smoothstep(t));
	}

	/** 0 outside 0..FLASH_TICKS; a peak at 0, a dip near 4, a second lower peak near 6, then decay. */
	public static float flashIntensity(float age) {
		if (age < 0.0F || age >= FLASH_TICKS) {
			return 0.0F;
		}
		float first = (float) Math.exp(-age * 0.55F);
		float second = age < 6.0F
				? 0.7F * (float) Math.exp(-(age - 6.0F) * (age - 6.0F) / 2.0F)
				: 0.7F * (float) Math.exp(-(age - 6.0F) * 0.6F);
		// The last few ticks fade to nothing so a flash never ends on a step.
		float tail = HemoEasing.clamp01((FLASH_TICKS - age) / 4.0F);
		return Math.max(first, second) * tail;
	}

	/**
	 * How closed the fog is for a camera at {@code reach} inside a bank (0 its centre, 1 its bound): 0 outside and at
	 * the bound, rising smoothly to 1 at {@link #FOG_FULL_REACH}, so flying through a bank never pops.
	 */
	public static float fogClosure(double reach) {
		return (float) HemoEasing.smoothstep(FOG_FROM_REACH, FOG_FULL_REACH, reach);
	}
}

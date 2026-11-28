package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;

/**
 * The Rend, Umbral Rend's family in the weapon grip (blood moveset, stage 3), as plain numbers: which gesture a hold of so
 * many ticks is, when the seam stitches, when the Eclipse Well's charge takes over, and what a release casts. The quick
 * window is every family's ({@link MovesetTuning#quickReleaseTicks}); the rest are the Rend's own. The cast's own numbers
 * stay in {@code UmbralRendRules} and {@code UmbralRendManip}.
 */
public final class UmbralRendFamilyRules {
	/** The seam stitches one body every this many ticks of its hold, the first on its first tick. */
	public static final int SEAM_TICKS = 6;
	/** The most bodies one seam stitches. */
	public static final int MAX_SEAMED = 6;
	/** How close to the aim a body must be to be stitched (cosine). */
	public static final double SEAM_DOT = 0.9D;
	/** A seamed body takes this much more from the Rend, and bleeds this long instead of the Rend's own. */
	public static final float SEAM_BONUS = 2.0F;
	public static final int SEAM_BLOOD_LOSS_TICKS = 160;
	/** The hold at which the Well's charge takes over from the seam, when the Well answers. */
	public static final int WELL_FROM = 40;
	/** The hold at which the Well is full: it collapses when it lapses. */
	public static final int WELL_FULL = 80;
	/** How far out the Well's charge sits along the aim. */
	public static final double WELL_REACH = 12.0D;
	/** Walking pace through the seam and through the Well's charge. */
	public static final double SEAM_PACE = 0.8D, WELL_PACE = 0.7D;
	/** How often the seam's stitches and the Well's charge are re-sent, and how long each cue lives. */
	public static final int CUE_REFRESH = 10;
	public static final int CUE_TICKS = 20;
	/**
	 * The Well's charge cue's count from the family: it tells the renderer the cue carries its own progress (the hold's,
	 * not a charged cast's), so the caster's own client does not read it off the R key's charge.
	 */
	public static final int WELL_CUE_COUNT = 2;

	/** What a hold is doing. */
	public enum Phase {
		/** Inside the quick window: a release now is the Rend. */
		QUICK,
		/** The seam: stitching bodies one by one. */
		SEAM,
		/** The Well's charge (the seam's stitches let go). */
		WELL
	}

	/** What a release casts. */
	public enum Release {
		/** Umbral Rend on every Obscured body in front. */
		REND,
		/** Umbral Rend, the seamed bodies harder. */
		SEAMED_REND,
		/** Eclipse Well, part charged: radius and life by charge, no collapse. */
		WELL_PARTIAL,
		/** Eclipse Well at full charge: it collapses on its heart when it lapses. */
		WELL_FULL
	}

	private UmbralRendFamilyRules() {
	}

	/** What a hold of {@code heldTicks} is doing, with the Well answering ({@code wellAvailable}) or not. */
	public static Phase phase(int heldTicks, boolean wellAvailable) {
		if (MovesetTuning.quickRelease(heldTicks)) return Phase.QUICK;
		if (wellAvailable && heldTicks >= WELL_FROM) return Phase.WELL;
		return Phase.SEAM;
	}

	/** Whether the seam stitches on the {@code heldTicks}-th tick of the hold, having stitched {@code seamed} already. */
	public static boolean stitchDue(int heldTicks, int seamed, boolean wellAvailable) {
		if (phase(heldTicks, wellAvailable) != Phase.SEAM || seamed >= MAX_SEAMED) return false;
		int since = heldTicks - Math.max(1, MovesetTuning.get().quickReleaseTicks());
		return since >= 0 && since % SEAM_TICKS == 0;
	}

	/**
	 * What a release after {@code heldTicks} casts. The Well answers only from {@link #WELL_FROM}, and only when it is
	 * available; without it every release is the Rend (none fizzles), harder on the seamed bodies when any were stitched.
	 */
	public static Release release(int heldTicks, boolean wellAvailable, int seamed) {
		Phase phase = phase(heldTicks, wellAvailable);
		if (phase == Phase.WELL) return heldTicks >= WELL_FULL ? Release.WELL_FULL : Release.WELL_PARTIAL;
		return phase == Phase.SEAM && seamed > 0 ? Release.SEAMED_REND : Release.REND;
	}

	/** The charge ticks a Well released after {@code heldTicks} is cast with: the hold itself, to the Well's full 80. */
	public static int wellCharge(int heldTicks) {
		return Math.max(0, Math.min(WELL_FULL, heldTicks));
	}

	/** How far the Well's charge has come after {@code heldTicks}, 0 at {@link #WELL_FROM} to 1 at full. */
	public static double wellProgress(int heldTicks) {
		return Math.max(0.0D, Math.min(1.0D, (heldTicks - WELL_FROM) / (double) (WELL_FULL - WELL_FROM)));
	}

	/** The walking pace through a hold of {@code heldTicks}. */
	public static double pace(int heldTicks, boolean wellAvailable) {
		return phase(heldTicks, wellAvailable) == Phase.WELL ? WELL_PACE : SEAM_PACE;
	}
}

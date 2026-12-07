package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;

/**
 * Ferric blood woken (ground blood, stage 3): its numbers and the pure maths of its three reactions. Slight turns the
 * pool to a bed of standing filings that lodges a burr and lays Lodestone in what stands in it; middle snaps the two
 * nearest enemies carrying Lodestone into each other (a lone one, marked first, into the pool), and bodies that meet in
 * time take the clash; major closes iron plates round the nearest marked enemies, which fold for
 * {@link #FOLD_TICKS} and crush, and spend the Lodestone. Nothing is built: no construct, no pillar, no block.
 */
public final class FerricWakingRules {
	private FerricWakingRules() {
	}

	/** Slight: how long the filings stand, and how often they lodge a burr in what stands in them. */
	public static final int FIELD_TICKS = 100;
	public static final int BURR_GAP = 20;

	/** Middle: how many bodies the filings snap together, and what meeting deals. */
	public static final int SNAPPED = 2;
	public static final float CLASH_DAMAGE = 3.0F;
	/** Bodies that meet within this many ticks of the snap clash; past it the pull lets go. */
	public static final int CLASH_TICKS = 10;
	/** Two boxes this near have met; a lone body this near (across the ground) its point in the pool has. */
	public static final double MEET_REACH = 0.15D, LANDED = 0.6D;
	/**
	 * The snap's pull, a lodestone's: {@link #SNAP_PULL} over the distance between them, blocks a tick, held between
	 * {@link #SNAP_LEAST} and {@link #SNAP_MOST}, so the nearer they come the harder they are drawn.
	 */
	public static final double SNAP_PULL = 1.6D, SNAP_LEAST = 0.45D, SNAP_MOST = 1.0D;

	/** Major: how long the plates fold before they crush. */
	public static final int FOLD_TICKS = 40;
	/** How many plates close on a body. */
	public static final int PLATES = 6;

	/** The most snaps and folding plates one spiller keeps at once; past it the oldest is let go. */
	public static final int MOST_SNAPS = 8;
	public static final int MOST_FOLDS = 8;

	/** How long each look lasts on a client. */
	public static final int TURN_LOOK_TICKS = 18, TOUCH_LOOK_TICKS = 12, SNAP_LOOK_TICKS = CLASH_TICKS + 4, CLASH_LOOK_TICKS = 16,
			CRUSH_LOOK_TICKS = 24;

	/** How hard, in blocks a tick, a body {@code distance} from what draws it is pulled. */
	public static double snapSpeed(double distance) {
		if (!(distance > 1.0E-6D)) return SNAP_MOST;
		return Math.max(SNAP_LEAST, Math.min(SNAP_MOST, SNAP_PULL / distance));
	}

	/**
	 * One tick's pull on each of two bodies {@code distance} apart: {@link #snapSpeed}, but never past halfway, so two
	 * drawn at each other meet in the middle rather than passing through.
	 */
	public static double pairStep(double distance) {
		return Math.min(snapSpeed(distance), Math.max(0.0D, distance) * 0.5D);
	}

	/** One tick's pull on a lone body {@code distance} from its point in the pool: {@link #snapSpeed}, never past it. */
	public static double loneStep(double distance) {
		return Math.min(snapSpeed(distance), Math.max(0.0D, distance));
	}

	/** Whether a snap {@code ticks} old may still clash. */
	public static boolean inTime(int ticks) {
		return ticks <= CLASH_TICKS;
	}

	/** What the plates' crush deals a body, from a pool of {@code ml}: the whole of the major reaction's damage. */
	public static float crush(float ml) {
		return SympathyRules.majorDamage(ml);
	}

	/** How far closed the plates are {@code age} ticks into their fold: slowly at first, then slamming shut. */
	public static double closed(double age) {
		double t = Math.max(0.0D, Math.min(1.0D, age / FOLD_TICKS));
		return 0.55D * t + 0.45D * t * t * t * t;
	}

	// ── The looks' cues ──

	/** The turn's count, by the pool's facing (its 3D data value): 1 to 6. */
	public static int facingCue(int facing) {
		return 1 + Math.floorMod(facing, 6);
	}

	/** The facing (its 3D data value) a turn's count carries. */
	public static int facingOf(int count) {
		return Math.floorMod(count - 1, 6);
	}

	/** {@code LODESTONE_BED}'s count for a burr lodging in a body standing in the filings. */
	public static final int TOUCH_CUE = 7;

	/** Whether a {@code LODESTONE_BED} count is a burr lodging rather than the turn. */
	public static boolean touchCue(int count) {
		return count == TOUCH_CUE;
	}

	/** {@code FILING_SNAP}'s count: 1 for a body snapped toward another, 2 for one snapped toward the pool. */
	public static final int TOWARD_BODY = 1, TOWARD_POOL = 2;
}

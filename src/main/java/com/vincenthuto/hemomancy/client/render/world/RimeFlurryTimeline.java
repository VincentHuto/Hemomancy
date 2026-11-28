package com.vincenthuto.hemomancy.client.render.world;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * The rime string's look (blood moveset, stage 3) as plain numbers: a flurry of five shards that leaves the Staff's
 * head as one tight knot and loosens as it flies, and the burst where it stops. The burst cracks the knot into a
 * hanging spray (0 to 2 ticks, an overshoot), lets the spray fall while crust plates frost in on the ground and on
 * the bodies, edge plates first (2 to 7), then whitens and flakes the plates away (7 to 14). Ticks, no Minecraft types.
 */
final class RimeFlurryTimeline {
	/** Shards in one flurry. */
	static final int SHARDS = 5;
	/** How far apart the shards sit at launch and by the burst, as a radius about the flurry's centre. */
	static final double KNOT = 0.08D, LOOSE = 0.5D;
	/** The flight a flurry has before it bursts on its own. */
	static final double FLIGHT_TICKS = 4.0D;
	/** First person draws the shards only from this flight age on: the Staff's head is too close before. */
	static final double FIRST_PERSON_FROM = 1.0D;
	/** Wisp flecks shed behind a shard at launch and by the burst. */
	static final int FLECKS_AT_LAUNCH = 1, FLECKS_AT_BURST = 4;

	/** The burst's phases, in ticks of the {@code RIME_SPLASH} cue. */
	static final double CRACK_END = 2.0D, SETTLE_END = 7.0D, FLAKE_END = 14.0D;
	/** Crust plates in the ground's sheet: an outer row frosts in first, then an inner row, then the centre. */
	static final int OUTER_PLATES = 6, INNER_PLATES = 3;
	/** Cards in the hanging spray, and how far the spray falls before it settles, as a share of the splash radius. */
	static final int SPRAY_CARDS = 9;
	static final double SPRAY_FALL = 0.9D;

	private RimeFlurryTimeline() {
	}

	/** How far the knot has loosened {@code age} ticks into flight, 0 (a knot) to 1 (a block apart). */
	static double loosen(double age) {
		return HemoEasing.easeOutCubic(HemoEasing.clamp01(age / FLIGHT_TICKS));
	}

	/** The shards' spread about the centre at {@code age}. */
	static double spread(double age) {
		return KNOT + (LOOSE - KNOT) * loosen(age);
	}

	/** Wisp flecks shed behind each shard at {@code age}: they thicken toward the burst. */
	static int flecks(double age) {
		return FLECKS_AT_LAUNCH + (int) Math.round((FLECKS_AT_BURST - FLECKS_AT_LAUNCH) * loosen(age));
	}

	/** Whether first person draws the shards yet. */
	static boolean firstPersonShows(double age) {
		return age >= FIRST_PERSON_FROM;
	}

	/** The spray's crack, 0 to a little past 1 and back to 1: the knot breaks open with an overshoot. */
	static double crack(double age) {
		if (age <= 0) return 0;
		if (age >= CRACK_END) return 1;
		return overshoot(age / CRACK_END);
	}

	/** How far the spray has fallen, 0 to 1: gravity-eased across the settle, against the blood's usual upward drift. */
	static double fall(double age) {
		return HemoEasing.easeInCubic(HemoEasing.clamp01((age - CRACK_END) / (SETTLE_END - CRACK_END)));
	}

	/**
	 * How far a crust plate in {@code row} (0 the outer row, 1 the inner, 2 the centre) has frosted in, 0 to 1: the
	 * outer row starts with the settle, each row inward a little later, each grown by a smoothstep.
	 */
	static double plate(double age, int row) {
		double start = CRACK_END + row * 1.2D;
		double end = start + 2.6D;
		return HemoEasing.smoothstep(HemoEasing.clamp01((age - start) / (end - start)));
	}

	/** How white the plates have turned, 0 to 1, over the flake. */
	static double whiten(double age) {
		return HemoEasing.smoothstep(HemoEasing.clamp01((age - SETTLE_END) / (FLAKE_END - SETTLE_END)));
	}

	/** The spray's own presence: full through the crack and most of the settle, gone as the plates take over. */
	static double sprayPresence(double age) {
		if (age < CRACK_END) return 1;
		return 1 - HemoEasing.smoothstep(HemoEasing.clamp01((age - CRACK_END - 2.5D) / (SETTLE_END - CRACK_END - 1.5D)));
	}

	/** The plates' presence: whole until the flake, then falling to nothing at its end. */
	static double platePresence(double age) {
		return 1 - HemoEasing.clamp01((age - SETTLE_END - 2.0D) / (FLAKE_END - SETTLE_END - 2.0D));
	}

	/** Flakes lifted off the plates at {@code age}, 0 before the flake. */
	static double flake(double age) {
		return HemoEasing.clamp01((age - SETTLE_END) / (FLAKE_END - SETTLE_END));
	}

	/** A rise past 1 that settles back on it (an ease-out with overshoot): 0 at 0, about 1.1 at its peak, 1 at 1. */
	private static double overshoot(double t) {
		double u = Math.max(0, Math.min(1, t)) - 1;
		return 1 + 2.70158D * u * u * u + 1.70158D * u * u;
	}
}

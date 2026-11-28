package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * The looks of Animus's stage 3 moveset as plain numbers (blood moveset, stage 3): the named timelines the Hematic Tide's
 * crest, the Hematic Slab, Blood Binding's heave and the condensed Blood Cloud's feed are drawn on. Visual only: the
 * server's rules ({@link HematicTideRules}, {@link HematicSlabRules}, {@link BloodBindingHeaveRules},
 * {@link BloodCloudCondenseRules}) own every window, hit and price, and nothing here gates play. Kept free of Minecraft
 * types so the timelines can be checked without a running game.
 */
public final class AnimusMovesetLookRules {
	// ── Hematic Tide ──

	/** Ticks a gathering crest takes to swell to a new stage, on the heartbeat. */
	public static final double TIDE_SWELL_TICKS = 8.0D;
	/** The broken crest's lip falls forward over these ticks, with an overshoot. */
	public static final double TIDE_LIP_FALL_END = 6.0D;
	/** Then it frays: widths grow, alpha falls, drips run down, to the entity's end. */
	public static final double TIDE_FRAY_END = HematicTideRules.BREAK_TICKS;
	/** How far the lip's fall overshoots before it settles. */
	public static final double TIDE_LIP_OVERSHOOT = 0.12D;
	/** How many past positions the wake ribbon behind a rolling crest is drawn through. */
	public static final int TIDE_WAKE_SAMPLES = 10;
	/** The gathering crest stands this far ahead of the caster's feet, as a share of its depth. */
	public static final double TIDE_GATHER_AHEAD = 0.9D;

	// ── Hematic Slab ──

	/** The slab rises out of the floor over its raise. */
	public static final double SLAB_EMERGE_END = HematicSlabRules.RAISE_TICKS;
	/** A struck dent snaps in over these ticks with an overshoot... */
	public static final double SLAB_STRUCK_END = 4.0D;
	/** ...and heals over by this tick. */
	public static final double SLAB_DIMPLE_END = 10.0D;
	/** Toppling, then landing and splashing into drips. */
	public static final double SLAB_TOPPLE_END = HematicSlabRules.FALL_TICKS;
	public static final double SLAB_SPLASH_TICKS = HematicSlabRules.SPLASH_TICKS;
	/** The thinnest a spent slab's membrane draws, as a share of its full thickness. */
	public static final double SLAB_THINNEST = 0.35D;

	// ── Blood Binding's heave ──

	/** The tendrils tear off the body's limbs and wrap its waist. */
	public static final double HEAVE_TEAR_END = 2.0D;
	/** After arrival the cord snaps back into the Staff's head. */
	public static final double HEAVE_SNAP_TICKS = BloodBindingHeaveRules.SNAP_TICKS;
	/** The clot drips along each body's path fade over these ticks. */
	public static final double HEAVE_DRIP_TICKS = 20.0D;
	/** The knot at the waist squeezes this much smaller each tick of the reel, down to {@link #HEAVE_KNOT_LEAST}. */
	public static final double HEAVE_KNOT_SQUEEZE = 0.045D;
	public static final double HEAVE_KNOT_LEAST = 0.45D;
	/** A reeled body reads as arrived a little before the server's own test, so the snap never trails the stop. */
	public static final double HEAVE_ARRIVE_SLACK = 0.25D;

	// ── The condensed Blood Cloud ──

	/** The feed thread grows from the Staff's head to the cloud's belly over the cloud's first fed ticks. */
	public static final double CLOUD_FORM_TICKS = 6.0D;
	/** On release the thread snaps and drips away over these ticks. */
	public static final double CLOUD_SNAP_TICKS = 10.0D;
	/** The fed ticks at which the thread is thickest and the belly darkest: the full charge. */
	public static final double CLOUD_FULL_FEED = BloodCloudCondenseRules.FULL_CHARGE_TICKS;
	public static final double CLOUD_THREAD_THIN = 0.06D;
	public static final double CLOUD_THREAD_THICK = 0.15D;

	/** In first person the near part of a stream from the Staff is skipped, so it never walls off the view. */
	public static final double FIRST_PERSON_SKIP = 0.4D;

	private AnimusMovesetLookRules() {
	}

	// ── Tide ──

	/** How far a new stage has swollen, 0 to 1, {@code since} ticks after it was reached. */
	public static double tideSwell(double since) {
		return HemoEasing.smoothstep(HemoEasing.clamp01(since / TIDE_SWELL_TICKS));
	}

	/** The crest's drawn stage between whole stages, {@code from} swelling to {@code to}. */
	public static double tideStageShown(double from, double to, double since) {
		return HemoEasing.lerp(from, to, tideSwell(since));
	}

	/** Width of a crest drawn at a stage between whole stages. */
	public static double tideWidth(double stage) {
		return between(stage, HematicTideRules.width(1), HematicTideRules.width(2), HematicTideRules.width(3));
	}

	/** Height of a crest drawn at a stage between whole stages. */
	public static double tideHeight(double stage) {
		return between(stage, HematicTideRules.height(1), HematicTideRules.height(2), HematicTideRules.height(3));
	}

	/** How far the lip has curled over across the block it is crossing, 0 to 1: one curl a block. */
	public static double tideLipCurl(double travelled) {
		double block = travelled - Math.floor(travelled);
		return HemoEasing.easeInOutCubic(block);
	}

	/** How far the broken lip has fallen forward, 0 to a little past 1 and back, {@code age} ticks into the break. */
	public static double tideLipFall(double age) {
		if (age <= 0.0D) return 0.0D;
		if (age >= TIDE_LIP_FALL_END) return 1.0D;
		double t = age / TIDE_LIP_FALL_END;
		// It reaches the ground at 80% of the fall, overshoots and settles back by the end.
		double land = HemoEasing.easeInCubic(Math.min(1.0D, t / 0.8D));
		double settle = HemoEasing.clamp01((t - 0.6D) / 0.4D);
		return land + TIDE_LIP_OVERSHOOT * Math.sin(Math.PI * settle);
	}

	/** How far the broken crest has frayed, 0 to 1, after its lip has fallen. */
	public static double tideFray(double age) {
		return HemoEasing.smoothstep(HemoEasing.clamp01((age - TIDE_LIP_FALL_END) / (TIDE_FRAY_END - TIDE_LIP_FALL_END)));
	}

	/**
	 * How tall a column across the crest's width stands, as a share of the crest's height, at {@code across} from its
	 * middle ({@code half} is half the width): full in the middle, tapering to a quarter at the ends.
	 */
	public static double tideColumnHeight(double across, double half) {
		if (half <= 0.0D) return 1.0D;
		double t = Math.min(1.0D, Math.abs(across) / half);
		return 0.25D + 0.75D * Math.sqrt(Math.max(0.0D, 1.0D - t * t));
	}

	// ── Slab ──

	/** How far the slab has risen out of the floor, 0 to 1. */
	public static double slabEmerge(double age) {
		return HemoEasing.smoothstep(HemoEasing.clamp01(age / SLAB_EMERGE_END));
	}

	/** How far the falling slab has toppled, 0 (upright) to 1 (flat on the strip). */
	public static double slabTopple(double age) {
		return HemoEasing.easeInOutCubic(HemoEasing.clamp01(age / SLAB_TOPPLE_END));
	}

	/** How far the landed or burst slab has splashed into drips, 0 to 1. */
	public static double slabSplash(double age) {
		return HemoEasing.clamp01(age / SLAB_SPLASH_TICKS);
	}

	/**
	 * How deep the struck dent is, {@code since} ticks after the strike: it snaps in with an overshoot over
	 * {@link #SLAB_STRUCK_END}, then heals over by {@link #SLAB_DIMPLE_END}. Zero outside.
	 */
	public static double slabDimple(double since) {
		if (since < 0.0D || since >= SLAB_DIMPLE_END) return 0.0D;
		if (since < SLAB_STRUCK_END) {
			double t = since / SLAB_STRUCK_END;
			return Math.sin(t * Math.PI / 2.0D) * (1.0D + 0.3D * Math.sin(t * Math.PI));
		}
		return 1.0D - HemoEasing.smoothstep((since - SLAB_STRUCK_END) / (SLAB_DIMPLE_END - SLAB_STRUCK_END));
	}

	/** The membrane's thickness as a share of full, thinning as the pool is spent. */
	public static double slabThickness(double pool) {
		double left = HemoEasing.clamp01(pool / HematicSlabRules.POOL);
		return SLAB_THINNEST + (1.0D - SLAB_THINNEST) * left;
	}

	// ── Heave ──

	/** The tear's burst at the waist, 1 to an overshoot and back, over {@link #HEAVE_TEAR_END}. */
	public static double heaveTear(double age) {
		double t = HemoEasing.clamp01(age / HEAVE_TEAR_END);
		return 1.0D + 0.35D * Math.sin(Math.PI * t);
	}

	/** The knot's size at the waist, {@code reelTicks} into the reel. */
	public static double heaveKnot(double reelTicks) {
		return Math.max(HEAVE_KNOT_LEAST, 1.0D - HEAVE_KNOT_SQUEEZE * Math.max(0.0D, reelTicks));
	}

	/**
	 * Whether a heaved body reads as arrived: a tugged body ({@code tugged}) once the tear is done; a reeled one when it
	 * is near its landing point or the reel has run its course.
	 */
	public static boolean heaveArrived(boolean tugged, double distanceToPoint, double age) {
		if (tugged) return age >= HEAVE_TEAR_END;
		return distanceToPoint <= BloodBindingHeaveRules.ARRIVE_DISTANCE + HEAVE_ARRIVE_SLACK
				|| age >= HEAVE_TEAR_END + BloodBindingHeaveRules.REEL_TICKS;
	}

	/** How far the cord has snapped back into the Staff's head, 0 to 1, {@code since} ticks after arrival. */
	public static double heaveSnap(double since) {
		return HemoEasing.easeInCubic(HemoEasing.clamp01(since / HEAVE_SNAP_TICKS));
	}

	/** How much of a clot drip laid {@code age} ticks ago still shows, 1 to 0. */
	public static double heaveDrip(double age) {
		return 1.0D - HemoEasing.clamp01(age / HEAVE_DRIP_TICKS);
	}

	// ── Cloud ──

	/** How far the feed thread has grown to the cloud's belly, 0 to 1. */
	public static double cloudForm(double fedTicks) {
		return HemoEasing.smoothstep(HemoEasing.clamp01(fedTicks / CLOUD_FORM_TICKS));
	}

	/** The feed thread's half-width: it thickens with every fed tick to the full charge. */
	public static double cloudThread(double fedTicks) {
		return HemoEasing.lerp(CLOUD_THREAD_THIN, CLOUD_THREAD_THICK, HemoEasing.clamp01(fedTicks / CLOUD_FULL_FEED));
	}

	/** How dark and low the cloud's belly hangs, 0 to 1, as the rain quickens. */
	public static double cloudBelly(double fedTicks) {
		return HemoEasing.smoothstep(HemoEasing.clamp01(fedTicks / CLOUD_FULL_FEED));
	}

	/** How far the released thread has snapped and dripped away, 0 to 1. */
	public static double cloudSnap(double burstAge) {
		return HemoEasing.easeInCubic(HemoEasing.clamp01(burstAge / CLOUD_SNAP_TICKS));
	}

	/** What is left of the bursting cloud's billows, 1 to 0, over the cloudburst. */
	public static double cloudBurstLeft(double burstAge) {
		return 1.0D - HemoEasing.smoothstep(HemoEasing.clamp01(burstAge / BloodCloudCondenseRules.RAIN_OUT_TICKS));
	}

	private static double between(double stage, double one, double two, double three) {
		double s = Math.max(1.0D, Math.min(3.0D, stage));
		return s <= 2.0D ? HemoEasing.lerp(one, two, s - 1.0D) : HemoEasing.lerp(two, three, s - 2.0D);
	}
}

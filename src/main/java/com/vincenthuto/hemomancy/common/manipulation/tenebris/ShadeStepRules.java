package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The shade step, Tenebris's school movement (blood moveset, stage 3), as plain numbers: the movement key's press blinks
 * the caster to a dark landing along the way they press, behind the first body on the line when there is room. Which way
 * the press goes, how far, where on the line it may land and in what order the spots are tried, the dry reach, the back
 * press's Umbral Reversal, when the client may guess the plain rush, and the look's timeline. {@link ShadeStepMove} reads
 * the level and asks these.
 */
public final class ShadeStepRules {
	/** How far the step reaches along the look, and along a strafe. */
	public static final double LOOK_REACH = 8.0D, STRAFE_REACH = 5.0D;
	/** The nearest a landing may be, along the line. */
	public static final double MIN_DISTANCE = 2.0D;
	/** The line is searched from its far end back in steps this long. */
	public static final double SAMPLE_STEP = 0.5D;
	/** A landing rises at most this far above the feet (a full Phantasmal Bloodlust set lifts the cap). */
	public static final double RISE_CAP = 2.5D;
	/** How far below a point on the line a landing's floor is looked for. */
	public static final int DROP_SEARCH = 3;
	/** The cross-up: the spots tried beyond the first body on the line, nearest first. */
	public static final double[] CROSS_UP = {1.5D, 2.5D};
	/** The sweep that finds bodies on the line. */
	public static final double SWEEP_RADIUS = 0.8D;
	/** A dry step reaches its work share of the way, never under this. */
	public static final double DRY_MIN_REACH = 3.0D;
	/** The step's price and its own cooldown; the price's Temper band is read at a second, so it is the price's own. */
	public static final double PRICE = 30.0D;
	public static final int COOLDOWN_TICKS = 24;
	public static final int PRICE_CADENCE = 20;
	/** Bodies the line crosses are Obscured this long, at most this many. */
	public static final int OBSCURED_TICKS = 40;
	public static final int MAX_CROSSED = 3;
	/** The body leaves the landing at this share of a block a tick along the step. */
	public static final double EXIT_SPEED = 0.3D;
	/** A walking input shorter than this along an axis does not count. */
	public static final double INPUT_EPS = 0.2D;

	// ── Umbral Reversal on the back press ──

	/** A harmable creature within this of the origin wakes the back press's Reversal. */
	public static final double REVERSAL_NEAR = 4.0D;
	/** Reversal's own search, straight back from the flat look, far to near. */
	public static final int REVERSAL_FAR = 8, REVERSAL_NEAR_LANDING = 2;
	/** The gesture's price (the R cast keeps its own) and its Obscured on the bodies near the origin. */
	public static final double REVERSAL_PRICE = 90.0D;
	public static final int REVERSAL_OBSCURED_TICKS = 80;

	// ── The look's timeline (SHADE_STEP), ticks from the step ──

	public static final int SINK_END = 3;
	public static final int RUN_START = 1, RUN_END = 5;
	public static final int RISE_START = 3, RISE_END = 7;
	public static final int FRAY_END = 14;
	/** The run's tail leaves the origin this many ticks behind its head. */
	public static final int RUN_TAIL_LAG = 2;
	/** How far the run bows to its seeded side at its middle, in blocks. */
	public static final double RUN_BOW = 0.3D;
	/** In first person the run is drawn only farther than this from the eyes. */
	public static final double FIRST_PERSON_NEAR = 3.0D;

	/** Which way a press goes. */
	public enum Kind {
		/** No input, or forward: along the look, rising at most the cap. */
		LOOK,
		/** Only a strafe: flat, along the strafe. */
		STRAFE,
		/** Back: Umbral Reversal when it answers, else the plain rush backwards. */
		BACK
	}

	/** What the back press does. */
	public enum Back {
		REVERSAL, RUSH
	}

	private ShadeStepRules() {
	}

	/** Which way a press with {@code forward} and {@code strafe} input (each -1 to 1, along the flat look) goes. */
	public static Kind kind(double forward, double strafe) {
		if (forward < -INPUT_EPS) return Kind.BACK;
		if (forward > INPUT_EPS) return Kind.LOOK;
		if (Math.abs(strafe) > INPUT_EPS) return Kind.STRAFE;
		return Kind.LOOK;
	}

	/** The walking input's share along the flat look. */
	public static double forward(Vec3 input, Vec3 look) {
		Vec3 flat = flat(look);
		if (flat.lengthSqr() < 1.0E-8D || input == null) return 0.0D;
		return new Vec3(input.x, 0.0D, input.z).dot(flat.normalize());
	}

	/** The walking input's share across the flat look (to the look's right). */
	public static double strafe(Vec3 input, Vec3 look) {
		Vec3 flat = flat(look);
		if (flat.lengthSqr() < 1.0E-8D || input == null) return 0.0D;
		Vec3 right = new Vec3(-flat.z, 0.0D, flat.x).normalize();
		return new Vec3(input.x, 0.0D, input.z).dot(right);
	}

	/** The step's direction: the whole look, or the strafe laid flat; zero for the back press (Reversal's own). */
	public static Vec3 direction(Kind kind, Vec3 input, Vec3 look) {
		return switch (kind) {
			case LOOK -> look.lengthSqr() < 1.0E-8D ? Vec3.ZERO : look.normalize();
			case STRAFE -> {
				Vec3 flat = flat(input);
				yield flat.lengthSqr() < 1.0E-8D ? Vec3.ZERO : flat.normalize();
			}
			case BACK -> Vec3.ZERO;
		};
	}

	/** How far a press of {@code kind} reaches. */
	public static double reach(Kind kind) {
		return kind == Kind.STRAFE ? STRAFE_REACH : kind == Kind.LOOK ? LOOK_REACH : 0.0D;
	}

	/** The reach a pulse that bought {@code workScale} of its work leaves: the work's share, never under the floor. */
	public static double dryReach(double reach, double workScale) {
		double work = Math.max(0.0D, Math.min(1.0D, workScale));
		return Math.min(reach, Math.max(DRY_MIN_REACH, reach * work));
	}

	/** The distances along a line {@code length} long that are tried for a landing, far to near, none under the minimum. */
	public static List<Double> samples(double length) {
		List<Double> distances = new ArrayList<>();
		for (double d = Math.floor(Math.max(0.0D, length) / SAMPLE_STEP) * SAMPLE_STEP; d >= MIN_DISTANCE - 1.0E-9D; d -= SAMPLE_STEP) {
			distances.add(d);
		}
		return distances;
	}

	/**
	 * The distances along the line tried for the cross-up beyond a body {@code bodyDistance} along it, nearest first,
	 * none past the line's {@code length} (a wall ends it).
	 */
	public static List<Double> crossUp(double bodyDistance, double length) {
		List<Double> distances = new ArrayList<>();
		for (double beyond : CROSS_UP) {
			double d = bodyDistance + beyond;
			if (d <= length + 1.0E-9D) distances.add(d);
		}
		return distances;
	}

	/** Whether a landing {@code rise} blocks above the feet may be taken: under the cap, or any with Phantasmal Bloodlust. */
	public static boolean risesWithin(double rise, boolean phantasmal) {
		return phantasmal || rise <= RISE_CAP + 1.0E-9D;
	}

	/** What the back press does: Reversal when it is known, ready and a harmable creature is near; else the plain rush. */
	public static Back back(boolean reversalKnown, boolean reversalReady, boolean foeNear) {
		return reversalKnown && reversalReady && foeNear ? Back.REVERSAL : Back.RUSH;
	}

	/**
	 * Whether the owner's client may guess the plain rush: every raw light sampled on the line is over
	 * {@link ShadeRules#MAX_LIGHT} and its mirror shows no shade there, so the server will find no dark landing.
	 */
	public static boolean predictsRush(int[] rawLights, boolean anySynthetic) {
		if (anySynthetic) return false;
		for (int light : rawLights) if (ShadeRules.dark(light, false)) return false;
		return true;
	}

	/** The SHADE_STEP cue's count: a seeded side (0 or 1) and whether a body was crossed, always at least 1. */
	public static int encode(int side, boolean crossed) {
		return 1 + (side & 1) + (crossed ? 2 : 0);
	}

	public static int side(int count) {
		return (Math.max(1, count) - 1) & 1;
	}

	public static boolean crossed(int count) {
		return ((Math.max(1, count) - 1) & 2) != 0;
	}

	// ── The look's curves, ticks from the step ──

	/** How far the body's shade has drained into the origin's pool, 0 to 1. */
	public static double sink(double age) {
		return HemoEasing.smoothstep(age / SINK_END);
	}

	/** Where the run's head is along the line, 0 (origin) to 1 (landing). */
	public static double runHead(double age) {
		return HemoEasing.easeInOutCubic((age - RUN_START) / (double) (RUN_END - RUN_START));
	}

	/** Where the run's tail is along the line: it leaves the origin {@link #RUN_TAIL_LAG} ticks after the head. */
	public static double runTail(double age) {
		return HemoEasing.easeInOutCubic((age - RUN_START - RUN_TAIL_LAG) / (double) (RUN_END - RUN_START));
	}

	/** How far the body has been drawn up out of the landing's pool, 0 to 1. */
	public static double rise(double age) {
		return HemoEasing.smoothstep((age - RISE_START) / (double) (RISE_END - RISE_START));
	}

	/** How far the step's ink has frayed, 0 to 1. */
	public static double fray(double age) {
		return HemoEasing.smoothstep((age - RISE_END) / (double) (FRAY_END - RISE_END));
	}

	/** The run's sideways bow at {@code u} along the line, toward the cue's seeded {@code side}. */
	public static double bow(int side, double u) {
		return (side == 0 ? -1.0D : 1.0D) * RUN_BOW * Math.sin(Math.PI * Math.max(0.0D, Math.min(1.0D, u)));
	}

	private static Vec3 flat(Vec3 vector) {
		return vector == null ? Vec3.ZERO : new Vec3(vector.x, 0.0D, vector.z);
	}
}

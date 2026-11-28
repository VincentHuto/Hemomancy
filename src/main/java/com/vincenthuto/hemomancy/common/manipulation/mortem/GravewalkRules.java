package com.vincenthuto.hemomancy.common.manipulation.mortem;

/**
 * Pure numbers for Gravewalk, Mortem's school movement (blood moveset, stage 3; {@link GravewalkStrike},
 * {@link GravewalkPassages}). The press sinks the walker into the ground (ticks 0 to 3), carries them a short way under
 * it (4 to 13), and lets them rise where it ends, harder the longer they lay still under; held at the passage's end they
 * lie under first. Sheltered from blows only while sinking and passing, unseen until the rise. Free of Minecraft types:
 * the ground ahead is read through {@link Ground}, so the JVM tests walk it on a made-up grid.
 */
public final class GravewalkRules {
	/** The press's price, through Gravewalk, as one pulse read at this cadence (the 1.5-a-second band). */
	public static final double PRESS_ML = 30.0D;
	public static final int PRESS_CADENCE = 20;
	/** Ticks before the key takes another walk, from the press. */
	public static final int COOLDOWN = 60;
	/** The sink runs to this tick, the passage to this one; the rise lasts this long. */
	public static final int SINK_END = 4, PASSAGE_END = 14, RISE_TICKS = 4;
	/** How far the passage carries each tick, and its whole length (shorter dry). */
	public static final double STEP = 0.7D, LENGTH = 7.0D, DRY_LENGTH = 5.0D;
	/** How far the heading turns toward the look each tick, in degrees. */
	public static final double STEER_DEGREES = 6.0D;
	/** How far the passage climbs and drops between two steps. */
	public static final int STEP_UP = 1, STEP_DOWN = 2;
	/** The longest the walker lies under, and its price: a pulse of blood each cadence (1 Temper a second). */
	public static final int LIE_MAX = 30, LIE_CADENCE = 10;
	public static final double LIE_ML = 6.0D;
	/** Bodies this close to the path take Necrosis from below for this long. */
	public static final double PATH_REACH = 1.0D;
	public static final int PATH_NECROSIS = 80;
	/** The rise: its reach, its base hit, what each ten ticks lain adds, its most, its Necrosis and its lift. */
	public static final double RISE_REACH = 2.5D;
	public static final float RISE_BASE = 2.0F, RISE_PER_TEN = 1.0F, RISE_MAX = 5.0F;
	public static final int RISE_NECROSIS = 120;
	public static final double RISE_LIFT = 0.3D;
	/** Creatures this close stop seeing the walker. */
	public static final double UNSEEN_RANGE = 24.0D;
	/** The server puts back a walker the client carried further than this from the start. */
	public static final double MAX_DRIFT = 8.5D;
	/** The vertical speed that lifts the crawling body up one step. */
	public static final double CLIMB = 0.55D;

	/** Where a walk stands. */
	public enum Phase {
		SINK, PASSAGE, LYING, RISING, DONE
	}

	/** Why a passage stopped where it did. */
	public enum Stop {
		/** It goes on. */
		NONE,
		/** Its length is walked. */
		LENGTH,
		/** A face it cannot climb. */
		WALL,
		/** A drop deeper than it steps down. */
		DROP,
		/** Water or another fluid ahead. */
		FLUID,
		/** Ground without a sturdy top (leaves, a slab of something soft). */
		SOFT
	}

	/** What a cell of the ground ahead is, to the walker. */
	public enum Cell {
		/** Nothing to stand in: open to the crawling body. */
		OPEN,
		/** A block with a sturdy top: footing, and a face when the body would stand in it. */
		SOLID,
		/** A block the body cannot pass and cannot stand on (leaves, a soft slab). */
		SOFT,
		/** Water, lava, any fluid. */
		FLUID
	}

	/** The ground the passage reads, cell by cell (block coordinates). */
	@FunctionalInterface
	public interface Ground {
		Cell at(int x, int y, int z);
	}

	/** Where the next step lands: the feet's block height change, or why it stops. */
	public record Step(int rise, Stop stop) {
		public static Step go(int rise) {
			return new Step(rise, Stop.NONE);
		}

		public static Step stop(Stop why) {
			return new Step(0, why);
		}

		public boolean stops() {
			return stop != Stop.NONE;
		}
	}

	private GravewalkRules() {
	}

	// ── The press ──

	/** Whether the press is Gravewalk's: on the ground, out of fluid, on sturdy footing, off cooldown. */
	public static boolean takesPress(boolean onGround, boolean inFluid, boolean sturdyFooting, boolean ready) {
		return onGround && !inFluid && sturdyFooting && ready;
	}

	/** Whether the key takes a walk {@code sincePress} ticks after the last (never pressed: {@link Long#MAX_VALUE}). */
	public static boolean ready(long sincePress) {
		return sincePress >= COOLDOWN;
	}

	/** How far the passage carries: its length, shorter when the press ran dry. */
	public static double length(boolean dry) {
		return dry ? DRY_LENGTH : LENGTH;
	}

	// ── The phases ──

	/** The phase of a walk {@code tick} ticks after the press, before it lies under or rises. */
	public static Phase phase(int tick) {
		if (tick < SINK_END) return Phase.SINK;
		if (tick < PASSAGE_END) return Phase.PASSAGE;
		return Phase.RISING;
	}

	/** Whether blows are cancelled: from tick 1 while sinking or passing, never while lying under or rising. */
	public static boolean sheltered(Phase phase, int tick) {
		return tick >= 1 && (phase == Phase.SINK || phase == Phase.PASSAGE);
	}

	/** Whether creatures stop seeing the walker: from tick 1 until the rise. */
	public static boolean unseen(Phase phase, int tick) {
		return tick >= 1 && (phase == Phase.SINK || phase == Phase.PASSAGE || phase == Phase.LYING);
	}

	/** Whether the walker lies under at the passage's end: the key still held, the press paid in full. */
	public static boolean liesUnder(boolean held, boolean dry) {
		return held && !dry;
	}

	/** Whether the walker, lying under for {@code lain} ticks, rises now. */
	public static boolean risesFromLying(boolean held, int lain) {
		return !held || lain >= LIE_MAX;
	}

	/** Whether a pulse of the lying falls due on this tick lain: as it begins, then each cadence. */
	public static boolean lyingPulseDue(int lain) {
		return lain >= 0 && lain % LIE_CADENCE == 0;
	}

	/** The rise's hit after {@code lain} ticks lying under, before Crimson Mastery: 2, one more each ten ticks, to 5. */
	public static float riseDamage(int lain) {
		return Math.min(RISE_MAX, RISE_BASE + RISE_PER_TEN * (Math.max(0, lain) / 10));
	}

	// ── The passage ──

	/**
	 * The next step from the feet's block ({@code x}, {@code y}, {@code z}) into the column {@code nx}, {@code nz}: level
	 * first, then up one, then down one and two. A cell the crawling body must pass needs only one open cell (a one-high
	 * gap is passed); footing needs a sturdy top. Fluid ahead stops it, so do a face it cannot climb, a deeper drop, and
	 * ground with no sturdy top.
	 */
	public static Step next(Ground ground, int x, int y, int z, int nx, int nz) {
		if (nx == x && nz == z) return Step.go(0);
		Cell front = ground.at(nx, y, nz);
		if (front == Cell.FLUID) return Step.stop(Stop.FLUID);
		if (front == Cell.SOFT) return Step.stop(Stop.SOFT);
		if (front == Cell.OPEN) {
			// Level, or down as far as it steps: the first sturdy top below the open cell is the footing.
			for (int down = 0; down <= STEP_DOWN; down++) {
				Cell floor = ground.at(nx, y - 1 - down, nz);
				if (floor == Cell.SOLID) return Step.go(-down);
				if (floor == Cell.FLUID) return Step.stop(Stop.FLUID);
				if (floor == Cell.SOFT) return Step.stop(Stop.SOFT);
			}
			return Step.stop(Stop.DROP);
		}
		// A face at the feet: up one when the cell over it, and over the walker, are open.
		Cell over = ground.at(nx, y + STEP_UP, nz);
		if (over == Cell.FLUID) return Step.stop(Stop.FLUID);
		if (over == Cell.OPEN && ground.at(x, y + STEP_UP, z) == Cell.OPEN) return Step.go(STEP_UP);
		return Step.stop(Stop.WALL);
	}

	/** Whether the passage has walked its length. */
	public static boolean walked(double travelled, boolean dry) {
		return travelled >= length(dry) - 1.0E-6D;
	}

	/** The next step of a passage {@code travelled} along: the usual stride, the last one cut to end at the walk's length. */
	public static double stepLength(double travelled, boolean dry) {
		return Math.max(0.0D, Math.min(STEP, length(dry) - travelled));
	}

	/**
	 * The heading after one tick of steering: {@code heading} turned toward {@code look} (both laid flat, as
	 * {@code {x, z}}) by no more than {@link #STEER_DEGREES}. Unit length out.
	 */
	public static double[] steer(double[] heading, double[] look) {
		double hx = heading[0], hz = heading[1];
		double h = Math.hypot(hx, hz);
		if (h < 1.0E-9D) return new double[] { 0.0D, 1.0D };
		hx /= h;
		hz /= h;
		double l = Math.hypot(look[0], look[1]);
		if (l < 1.0E-9D) return new double[] { hx, hz };
		double lx = look[0] / l, lz = look[1] / l;
		double angle = Math.atan2(hx * lz - hz * lx, hx * lx + hz * lz);
		double max = Math.toRadians(STEER_DEGREES);
		double turn = Math.max(-max, Math.min(max, angle));
		double cos = Math.cos(turn), sin = Math.sin(turn);
		return new double[] { hx * cos - hz * sin, hx * sin + hz * cos };
	}

	/** Whether the walker has strayed far enough from the start to be put back. */
	public static boolean drifted(double fromStart) {
		return fromStart > MAX_DRIFT;
	}

	/** The vertical speed for a step that rises {@code rise} blocks: a lift to climb, nothing level, the fall's own down. */
	public static double climb(int rise, double fall) {
		return rise > 0 ? CLIMB : Math.min(0.0D, fall);
	}

	// ── What a client heard ──

	/** Ticks a client waits past a walk's longest end before it forgets the walk, for a late or bunched packet. */
	public static final int HEARD_MARGIN = 20;

	/**
	 * The most ticks a walk can still run once its server has said it is in {@code phase}: from the sink or the passage,
	 * the whole passage, the longest lie and the rise; lying, the longest lie and the rise; rising, the rise.
	 */
	public static int longestFrom(Phase phase) {
		return switch (phase) {
			case SINK, PASSAGE -> PASSAGE_END + LIE_MAX + RISE_TICKS;
			case LYING -> LIE_MAX + RISE_TICKS;
			case RISING -> RISE_TICKS;
			case DONE -> 0;
		};
	}

	/**
	 * The game tick after which a client forgets a walk it heard was in {@code phase} at {@code heardAt}, with nothing
	 * since: its end can be no later than the walk's own length, so a walker whose end never reached this client (it
	 * stopped tracking them, they logged out or changed world mid-walk) is drawn again.
	 */
	public static long forgetAfter(Phase phase, long heardAt) {
		return heardAt + longestFrom(phase) + HEARD_MARGIN;
	}

	// ── The mound's timeline (ticks within each phase) ──

	/** The sink drawn, 0 to 1. */
	public static double sink(double age) {
		return Math.clamp(age / SINK_END, 0.0D, 1.0D);
	}

	/** The rise drawn, 0 to 1, with its overshoot: past 1 at its height. */
	public static double rise(double age) {
		double t = Math.clamp(age / 6.0D, 0.0D, 1.0D);
		return t + Math.sin(t * Math.PI) * 0.15D;
	}
}

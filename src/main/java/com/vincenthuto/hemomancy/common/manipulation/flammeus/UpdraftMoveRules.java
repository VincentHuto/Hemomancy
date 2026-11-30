package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/**
 * Pure rules for the Updraft, Flammeus's school movement (blood moveset, stage 3; owned by Scalding Updraft, its forms
 * on the key's gestures): which jet a gesture lights, the jet's thrust, cap and steer each tick, the scald under the
 * soles, the hang and its stoke, the plunge and the slam, the prices and cooldowns, and the longest the body can stay
 * up. The vertical model is vanilla's own air physics (gravity then drag each tick), so the server's record of a jet it
 * drives matches what the owner's client makes of the same pushes. Every number is a first value.
 */
public final class UpdraftMoveRules {
	/** The jet a gesture lights, the memory that owns and pays it, and its numbers. */
	public enum Form {
		/** The plain press. */
		SCALDING("scalding_updraft", 8, 0.9D, 0.05D, 30.0D, 40),
		/** The press looking up: the long, steep jet. */
		SOARING("soaring_updraft", 12, 1.1D, 0.03D, 40.0D, 50),
		/** The press while sneaking: a short hop that throws bodies out. */
		EXPULSIVE("expulsive_updraft", 3, 0.6D, 0.05D, 45.0D, 60);

		public final String owner;
		public final int jetTicks;
		public final double cap;
		public final double steer;
		public final double price;
		public final int cooldownTicks;

		Form(String owner, int jetTicks, double cap, double steer, double price, int cooldownTicks) {
			this.owner = owner;
			this.jetTicks = jetTicks;
			this.cap = cap;
			this.steer = steer;
			this.price = price;
			this.cooldownTicks = cooldownTicks;
		}
	}

	/** The Suspended form, which owns the hold's hang and slam and pays its pulses. */
	public static final String HANG_OWNER = "suspended_updraft";

	// ── The jet ──

	/** Upward speed the press sets at least, a jump's, so the body leaves the ground at once. */
	public static final double FIRST_LIFT = 0.42D;
	/** Upward speed each tick of the jet adds while under the cap. */
	public static final double THRUST = 0.16D;
	/** Looking up further than this picks the Soaring jet. */
	public static final double LOOK_UP_DEGREES = 40.0D;
	/** Vanilla's air physics: gravity, then vertical drag, and horizontal friction, each tick. */
	public static final double GRAVITY = 0.08D, DRAG = 0.98D, AIR_FRICTION = 0.91D;

	// ── The scald ──

	/** The column under the soles each jet tick scalds: half its width and its depth. */
	public static final double COLUMN_HALF_WIDTH = 0.75D, COLUMN_DEPTH = 3.0D;
	public static final float SCALD_DAMAGE = 1.0F;
	public static final int SCALD_SEARING_TICKS = 60;
	/**
	 * The wash at the press of a Scalding or Soaring jet: the heat that spills round the feet as it lights singes what
	 * stands near, a little and once a press (2026-11-29, the owner's ask). Expulsive has its throw instead.
	 */
	public static final double WASH_RADIUS = 2.0D;
	public static final float WASH_DAMAGE = 1.0F;
		/** Expulsive's throw at the press: its reach round the feet, damage, and how hard it throws. */
	public static final double THROW_RADIUS = 3.0D;
	public static final float THROW_DAMAGE = 2.0F;
	public static final double THROW_OUT = 0.8D, THROW_UP = 0.6D;

	// ── The hang, the plunge, the slam ──

	public static final int HANG_MAX_TICKS = 30;
	/** A hang pulse every this many hang ticks (0, 10, 20), each banking one stoke. */
	public static final int HANG_PULSE_EVERY = 10;
	public static final double HANG_PULSE_ML = 6.0D;
	/** The share of horizontal speed the hang keeps each tick. */
	public static final double HANG_KEEP = 0.5D;
	public static final int MAX_STOKE = 3;
	public static final double PLUNGE_SPEED = 1.4D;
	public static final int PLUNGE_MAX_TICKS = 40;
	public static final double SLAM_BASE_RADIUS = 1.5D, SLAM_RADIUS_PER_STOKE = 0.5D;
	public static final int SLAM_BASE_SEARING = 40, SLAM_SEARING_PER_STOKE = 20;
	public static final double SLAM_OUT = 0.4D, SLAM_UP = 0.2D;

	// ── Fall distance and the floating kick ──

	/** The most ticks a coast after the jet keeps fall distance at nothing above the take-off height. */
	public static final int COAST_MAX_TICKS = 200;
	/** The server kicks a client that floats this long; the longest Updraft stays well under {@link #FLOAT_LIMIT}. */
	public static final int FLOATING_KICK_TICKS = 80, FLOAT_LIMIT = 60;

	// ── Cues (the looks read these) ──

	/** The launch cue outlives the jet by the trail and its fray. */
	public static final int TRAIL_TICKS = 6, FRAY_TICKS = 6;
	/** The hang cue is re-sent on each hang pulse and at the plunge, and lives this long past it. */
	public static final int HANG_CUE_TICKS = 14;
	public static final int SLAM_CUE_TICKS = 18;

	private UpdraftMoveRules() {
	}

	/**
	 * The jet a press lights: sneaking picks Expulsive (it wins over looking up), looking up more than
	 * {@link #LOOK_UP_DEGREES} picks Soaring, else Scalding. A gesture whose form is not {@code known} (known and
	 * unlocked) falls to Scalding. {@code pitch} is the entity's: negative looks up.
	 */
	public static Form gesture(boolean sneaking, float pitch, Predicate<Form> known) {
		if (sneaking) return known.test(Form.EXPULSIVE) ? Form.EXPULSIVE : Form.SCALDING;
		if (-pitch > LOOK_UP_DEGREES) return known.test(Form.SOARING) ? Form.SOARING : Form.SCALDING;
		return Form.SCALDING;
	}

	/** The press's first tick: upward speed at least a jump's. */
	public static double lift(double vy) {
		return Math.max(vy, FIRST_LIFT);
	}

	/** One tick of the jet: {@link #THRUST} (at the work share) added while upward speed is under the cap. */
	public static double thrust(double vy, double cap, double work) {
		double top = cap * clampWork(work);
		return vy < top ? Math.min(top, vy + THRUST * clampWork(work)) : vy;
	}

	/** Vanilla's air physics on upward speed between two ticks. */
	public static double fall(double vy) {
		return (vy - GRAVITY) * DRAG;
	}

	/** Vanilla's air friction on horizontal speed between two ticks. */
	public static double drift(double horizontal) {
		return horizontal * AIR_FRICTION;
	}

	/** What steering adds each tick: along the walking input laid flat, {@code steer} long; nothing standing still. */
	public static Vec3 steer(Vec3 input, double steer) {
		if (input == null) return Vec3.ZERO;
		Vec3 flat = new Vec3(input.x, 0.0D, input.z);
		return flat.lengthSqr() < 1.0E-6D ? Vec3.ZERO : flat.normalize().scale(steer);
	}

	/** Whether a hang pulse falls due on the {@code hangTicks}-th hang tick (0, 10, 20). */
	public static boolean hangPulseDue(int hangTicks) {
		return hangTicks >= 0 && hangTicks < HANG_MAX_TICKS && hangTicks % HANG_PULSE_EVERY == 0;
	}

	/** The stoke after one more paid hang pulse. */
	public static int stoke(int stoke) {
		return Math.max(0, Math.min(MAX_STOKE, stoke + 1));
	}

	public static double slamRadius(int stoke) {
		return SLAM_BASE_RADIUS + SLAM_RADIUS_PER_STOKE * clampStoke(stoke);
	}

	/** The slam before Crimson Mastery. */
	public static float slamDamage(int stoke) {
		return 1.0F + clampStoke(stoke);
	}

	public static int slamSearingTicks(int stoke) {
		return SLAM_BASE_SEARING + SLAM_SEARING_PER_STOKE * clampStoke(stoke);
	}

	/** Blood a second a form's press costs, read over its cooldown: what its Temper band is read from. */
	public static double mlPerSecond(Form form) {
		return form.price * 20.0D / Math.max(1, form.cooldownTicks);
	}

	/** Blood a second the hang's pulses cost. */
	public static double hangMlPerSecond() {
		return HANG_PULSE_ML * 20.0D / HANG_PULSE_EVERY;
	}

	/**
	 * Ticks upward speed {@code vy} stays above nothing once the jet stops pushing: the coast to the apex, read with
	 * vanilla's air physics.
	 */
	public static int coastTicks(double vy) {
		int ticks = 0;
		double v = vy;
		while (v > 0.0D && ticks < COAST_MAX_TICKS) {
			v = fall(v);
			if (v > 0.0D) ticks++;
		}
		return ticks;
	}

	/** Upward speed {@code form}'s jet leaves the body with at its last tick, from standing. */
	public static double jetTop(Form form) {
		double vy = lift(0.0D);
		for (int tick = 1; tick < form.jetTicks; tick++) vy = thrust(fall(vy), form.cap, 1.0D);
		return vy;
	}

	/**
	 * The longest run with no falling a press and hold can give: the Soaring jet, its coast to the apex and a full hang.
	 * Pinned under {@link #FLOAT_LIMIT}, well under the server's {@link #FLOATING_KICK_TICKS}.
	 */
	public static int longestFloat() {
		int longest = 0;
		for (Form form : Form.values()) longest = Math.max(longest, form.jetTicks + coastTicks(jetTop(form)) + HANG_MAX_TICKS);
		return longest;
	}

	/** The launch cue's count: 1 + the form's ordinal. */
	public static int launchCue(Form form) {
		return 1 + form.ordinal();
	}

	/** The hang cue's count: 1 + stoke, and 8 more once the body plunges. */
	public static int hangCue(int stoke, boolean plunging) {
		return 1 + clampStoke(stoke) + (plunging ? 8 : 0);
	}

	/** The slam cue's count: 1 + stoke. */
	public static int slamCue(int stoke) {
		return 1 + clampStoke(stoke);
	}

	private static int clampStoke(int stoke) {
		return Math.max(0, Math.min(MAX_STOKE, stoke));
	}

	private static double clampWork(double work) {
		return Math.max(0.0D, Math.min(1.0D, work));
	}
}

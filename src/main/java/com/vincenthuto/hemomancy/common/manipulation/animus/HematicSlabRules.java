package com.vincenthuto.hemomancy.common.manipulation.animus;

import net.minecraft.world.phys.Vec3;

/**
 * The Hematic Slab as plain numbers (blood moveset, stage 3): Animus's school guard. Aimed at a sturdy floor the guard
 * raises a slab of the caster's blood there, held up while fed; it walks with the aim, soaks whole hits for dearer blood
 * than the plain block until its pool is spent, and topples on what stands before it when the guard is let go. Aimed
 * anywhere else it claims nothing and the plain block (and the Riposte) answer. Every number is a first value.
 */
public final class HematicSlabRules {
	/** How far out the slab may stand, from the caster's feet, flat. */
	public static final double MAX_DISTANCE = 6.0D;
	/** A floor aimed closer than this is pushed out to it. */
	public static final double MIN_DISTANCE = 2.0D;
	/** The pick reaches a little past the slab's furthest stand so the claim is read on the slab's own rule. */
	public static final double REACH_SCALE = 1.5D;
	/** Ticks between the hold's pulses. */
	public static final int CADENCE = 10;
	/** The first pulse raises the slab. */
	public static final double RAISE_PRICE = 30.0D;
	/** Each pulse after it, and the fall. */
	public static final double UPKEEP_PRICE = 4.0D;
	/** Blood paid for every point the slab soaks; burns no Temper. */
	public static final double ML_PER_POINT = 6.0D;
	/** Points the slab soaks before it bursts. */
	public static final double POOL = 20.0D;
	/** A projectile strikes for at least this much. */
	public static final double MIN_PROJECTILE_POINTS = 1.0D;
	/** Ticks the slab takes to rise. */
	public static final int RAISE_TICKS = 6;
	/** The longest the slab is held before it falls by itself. */
	public static final int HOLD_CAP_TICKS = 200;
	/** Ticks the slab takes to topple, and the splash after a fall or a burst. */
	public static final int FALL_TICKS = 8;
	public static final int SPLASH_TICKS = 8;
	/** Blocks a tick the slab's foot walks toward the aim. */
	public static final double FOLLOW_SPEED = 0.35D;
	/** The highest step the slab's foot takes up or down at once. */
	public static final int MAX_STEP = 1;
	public static final double WIDTH = 3.0D;
	public static final double HEIGHT = 2.5D;
	public static final double THICKNESS = 0.5D;
	/** The fall's hit on each body in the strip, times Crimson Mastery, and how hard it knocks them away. */
	public static final double FALL_DAMAGE = 3.0D;
	public static final double FALL_KNOCKBACK = 0.6D;
	/** The strip the slab lands on: its own width across, this deep away from the caster. */
	public static final double STRIP_DEPTH = 2.0D;
	/** How fast the caster walks while holding the slab, as a share of their pace. */
	public static final double PACE = 0.6D;

	private HematicSlabRules() {
	}

	/** The phases the slab entity shows, in order; their index is synced. */
	public enum Phase {
		RAISE, HOLD, FALL, BURST;

		public static Phase byId(int id) {
			Phase[] all = values();
			return id >= 0 && id < all.length ? all[id] : HOLD;
		}
	}

	/**
	 * Whether the guard raises the slab at what the aim found: the top face of a sturdy block no more than
	 * {@link #MAX_DISTANCE} out, flat. A creature in front of the floor, a wall, a ceiling or the air claims nothing.
	 */
	public static boolean claims(boolean topFace, boolean sturdy, double flatDistance) {
		return topFace && sturdy && flatDistance <= MAX_DISTANCE;
	}

	/** A distance from the caster held to the slab's band, {@link #MIN_DISTANCE} to {@link #MAX_DISTANCE}. */
	public static double clampDistance(double flatDistance) {
		return Math.max(MIN_DISTANCE, Math.min(MAX_DISTANCE, flatDistance));
	}

	/** Where the slab's foot stands for an aimed point {@code at}: along the same flat line from {@code feet}, held to the band. */
	public static Vec3 stand(Vec3 feet, Vec3 at) {
		Vec3 flat = new Vec3(at.x - feet.x, 0.0D, at.z - feet.z);
		double distance = flat.length();
		if (distance < 1.0E-6D) return new Vec3(feet.x, at.y, feet.z);
		Vec3 out = flat.scale(clampDistance(distance) / distance);
		return new Vec3(feet.x + out.x, at.y, feet.z + out.z);
	}

	/** One tick of the foot walking from {@code from} toward {@code to}, flat, at most {@link #FOLLOW_SPEED}. */
	public static Vec3 follow(Vec3 from, Vec3 to) {
		Vec3 flat = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
		double distance = flat.length();
		if (distance <= FOLLOW_SPEED) return new Vec3(to.x, from.y, to.z);
		Vec3 step = flat.scale(FOLLOW_SPEED / distance);
		return new Vec3(from.x + step.x, from.y, from.z + step.z);
	}

	/** Whether the foot may take a step of {@code rise} blocks (negative: down) to a new floor. */
	public static boolean stepAllowed(int rise) {
		return Math.abs(rise) <= MAX_STEP;
	}

	/** What a strike of {@code amount} counts for: a projectile at least {@link #MIN_PROJECTILE_POINTS}. */
	public static double points(double amount, boolean projectile) {
		double points = Math.max(0.0D, amount);
		return projectile ? Math.max(MIN_PROJECTILE_POINTS, points) : points;
	}

	/** The blood a strike of {@code points} costs the caster. */
	public static double strikePrice(double points) {
		return Math.max(0.0D, points) * ML_PER_POINT;
	}

	/** The pool left after a strike; the slab bursts at 0. */
	public static double poolAfter(double pool, double points) {
		return Math.max(0.0D, pool - Math.max(0.0D, points));
	}

	public static boolean bursts(double pool) {
		return pool <= 0.0D;
	}

	/** The most blood the slab soaks before it bursts. */
	public static double maxSoakPrice() {
		return strikePrice(POOL);
	}

	/** What a pulse costs: the raise when no slab stands yet, else the upkeep. */
	public static double pulsePrice(boolean standing) {
		return standing ? UPKEEP_PRICE : RAISE_PRICE;
	}

	/** Whether a slab held {@code heldTicks} falls by itself. */
	public static boolean fallsByItself(int heldTicks) {
		return heldTicks >= HOLD_CAP_TICKS;
	}

	/**
	 * Whether a point {@code away} blocks out from the slab's face, away from the caster, and {@code across} from its
	 * middle lies in the strip the slab falls on.
	 */
	public static boolean inFallStrip(double away, double across) {
		return away >= 0.0D && away <= STRIP_DEPTH && Math.abs(across) <= WIDTH / 2.0D;
	}

	/** Whether a plain block's blocked point costs less than the slab's soaked one at {@code plainMlPerPoint}. */
	public static boolean dearerThanThePlainBlock(double plainMlPerPoint) {
		return ML_PER_POINT > plainMlPerPoint;
	}
}

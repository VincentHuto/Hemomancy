package com.vincenthuto.hemomancy.common.manipulation.lux;

import net.minecraft.world.phys.Vec3;

/**
 * The Wake glide, Lux's school movement (blood moveset, stage 3), as plain numbers: the movement key held in the air
 * becomes a drift that trades speed for height, never flight. Each tick, after vanilla's gravity and drag: a pull-up
 * when the look is above level (speed for height, no thrust), else a little thrust along the flat look up to the cruise
 * cap; then the fall is clamped. Looking steeply down while already falling fast is a stoop: a deeper clamp and a higher
 * cap. Each pulse lights what the caster glides over.
 */
public final class WakeGlideRules {
	/** The claim: the body must be rising slower than this (near a jump's top, or falling). */
	public static final double CLAIM_MAX_RISE = 0.25D;
	/** The pull-up: above this horizontal speed, each tick trades this much of it for this much lift. */
	public static final double PULL_UP_MIN_SPEED = 0.6D, PULL_UP_LOSS = 0.08D, PULL_UP_LIFT = 0.16D;
	/** How far above level the look must be for a pull-up (look y). */
	public static final double PULL_UP_LOOK = 0.05D;
	/** Thrust along the flat look each tick, while under the cap. */
	public static final double THRUST = 0.04D;
	/** The level cruise cap and the stoop's. */
	public static final double CRUISE_CAP = 0.55D, STOOP_CAP = 1.0D;
	/** The fall clamp, and the stoop's. */
	public static final double FALL_CLAMP = -0.08D, STOOP_CLAMP = -0.6D;
	/** A stoop: the look this many degrees below level, while already falling faster than this. */
	public static final double STOOP_PITCH_DEGREES = 45.0D, STOOP_FALL = 0.2D;
	/** Vanilla's gravity and air drag, for the server's own record of the glide. */
	public static final double GRAVITY = 0.08D, VERTICAL_DRAG = 0.98D, HORIZONTAL_DRAG = 0.91D;
	/** The pulse: this often, this much blood, lighting bodies in a box this far out and this far down from the feet. */
	public static final int PULSE_TICKS = 10;
	public static final double PULSE_ML = 5.0D, LIGHT_OUT = 4.0D, LIGHT_DOWN = 6.0D;
	public static final int LIGHT_TICKS = 60;
	/**
	 * Falling this much faster than the glide allows, this many ticks running, the server ends a glide its client lost
	 * (half a second, so a reported movement that lags the client's own by a round trip never trips it).
	 */
	public static final double OVERRUN_SLACK = 0.12D;
	public static final int OVERRUN_TICKS = 10;

	// ── Cues (ManipulationVisuals WAKE_GLIDE, keyed to the caster; the crown keyed to each lit body) ──

	/** The glide's pose, the caster cue's count; the crown on a lit body is its own count. */
	public static final int CUE_CRUISE = 1, CUE_STOOP = 2, CUE_PULL_UP = 3, CUE_CROWN = 4;
	/** How long a pose cue lives before the next pulse refreshes it, and the crown's life. */
	public static final int CUE_TICKS = PULSE_TICKS + 6, CROWN_TICKS = 10;
	/** Each falling stream's look phases: it drops, then fades. */
	public static final int STREAM_DROP_TICKS = 6, STREAM_FADE_TICKS = 12;

	private WakeGlideRules() {
	}

	/** What the glide is doing this tick. */
	public enum Pose {
		CRUISE, STOOP, PULL_UP;

		public int cue() {
			return switch (this) {
				case CRUISE -> CUE_CRUISE;
				case STOOP -> CUE_STOOP;
				case PULL_UP -> CUE_PULL_UP;
			};
		}
	}

	/**
	 * Whether the hold may become a glide: in the air, not in water, not on elytra or creative wings, rising slower than
	 * {@link #CLAIM_MAX_RISE}, the Wake's own channel not running, and nothing for plain blood's latch to take.
	 */
	public static boolean claims(boolean airborne, boolean inWater, boolean fallFlying, boolean flying, double rise,
			boolean channelling, boolean plainLatchTakesNothing) {
		return airborne && !inWater && !fallFlying && !flying && rise < CLAIM_MAX_RISE && !channelling && plainLatchTakesNothing;
	}

	/** Whether the look is a stoop's: steeply down while the body already falls fast. */
	public static boolean stooping(Vec3 velocity, Vec3 look) {
		return look.y < -Math.sin(Math.toRadians(STOOP_PITCH_DEGREES)) && velocity.y < -STOOP_FALL;
	}

	public static Pose pose(Vec3 velocity, Vec3 look) {
		if (look.y > PULL_UP_LOOK) return Pose.PULL_UP;
		return stooping(velocity, look) ? Pose.STOOP : Pose.CRUISE;
	}

	/** The fall clamp for this tick. */
	public static double clamp(Vec3 velocity, Vec3 look) {
		return stooping(velocity, look) ? STOOP_CLAMP : FALL_CLAMP;
	}

	/**
	 * One tick of the glide on {@code velocity} (already through vanilla's gravity and drag): the pull-up or the thrust,
	 * then the clamp. Speed carried in above the cap is not added to; air drag bleeds it.
	 */
	public static Vec3 step(Vec3 velocity, Vec3 look) {
		boolean stoop = stooping(velocity, look);
		double cap = stoop ? STOOP_CAP : CRUISE_CAP;
		double x = velocity.x, z = velocity.z, y = velocity.y;
		double speed = Math.sqrt(x * x + z * z);
		if (look.y > PULL_UP_LOOK) {
			if (speed > PULL_UP_MIN_SPEED + 1.0E-9D) {
				double kept = Math.max(0.0D, speed - PULL_UP_LOSS) / speed;
				x *= kept;
				z *= kept;
				y += PULL_UP_LIFT;
			}
		} else if (speed < cap) {
			Vec3 flat = new Vec3(look.x, 0.0D, look.z);
			if (flat.lengthSqr() > 1.0E-6D) {
				flat = flat.normalize().scale(THRUST);
				x += flat.x;
				z += flat.z;
				double after = Math.sqrt(x * x + z * z);
				if (after > cap) {
					x *= cap / after;
					z *= cap / after;
				}
			}
		}
		return new Vec3(x, Math.max(y, stoop ? STOOP_CLAMP : FALL_CLAMP), z);
	}

	/** Vanilla's gravity and air drag on {@code velocity}, the tick's start of the server's own record. */
	public static Vec3 drag(Vec3 velocity) {
		return new Vec3(velocity.x * HORIZONTAL_DRAG, (velocity.y - GRAVITY) * VERTICAL_DRAG, velocity.z * HORIZONTAL_DRAG);
	}

	/** Whether a body falling at {@code fall} is plainly not gliding: faster than this tick's clamp by the slack. */
	public static boolean overruns(double fall, double clamp) {
		return fall < clamp - OVERRUN_SLACK;
	}

	/** Whether a pulse falls due {@code ticks} ticks into the glide (the first at the latch, tick 0). */
	public static boolean pulseDue(int ticks) {
		return ticks % PULSE_TICKS == 0;
	}

	/** A stream's drop and fade, 0 to 1 each, {@code age} ticks after it left the soles. */
	public static double streamDrop(double age) {
		return Math.max(0.0D, Math.min(1.0D, age / STREAM_DROP_TICKS));
	}

	public static double streamFade(double age) {
		return Math.max(0.0D, Math.min(1.0D, (age - STREAM_DROP_TICKS) / (STREAM_FADE_TICKS - STREAM_DROP_TICKS)));
	}
}

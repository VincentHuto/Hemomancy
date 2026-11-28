package com.vincenthuto.hemomancy.common.manipulation.lux;

import net.minecraft.world.phys.Vec3;

/**
 * The Specular Pane, Lux's school guard (blood moveset, stage 3), as plain numbers and geometry: a kite of light held
 * before the caster that sends projectiles somewhere else instead of stopping them. Back at an Illuminated shooter, off
 * its face otherwise. Its mirror maths ({@link #reflect}) is also what banks the glint off a wall.
 */
public final class SpecularPaneRules {
	/** The pane's centre: this far along the look from the eye, and this far down the pane's own up axis. */
	public static final double REACH = 1.1D, DROP = 0.3D;
	/** Half the pane's width and height (the collision rectangle of the kite). */
	public static final double HALF_WIDTH = 0.9D, HALF_HEIGHT = 1.1D;
	/** The most the pane turns toward the look each tick, in degrees. */
	public static final double TURN_DEGREES = 20.0D;
	/** Slack added to a projectile's speed when searching for what may cross the pane next tick. */
	public static final double SEARCH_SLACK = 0.5D;
	/** The fastest shot the early catch searches for, in blocks a tick; anything faster is the backstop's. */
	public static final double MAX_SEARCH_SPEED = 6.0D;
	/** Either side of the look a striker or a shot must come from to be met, in degrees. */
	public static final double ARC_DEGREES = 60.0D;
	/** Ticks after a raise that the pane is fresh, and the least gap from the last lower for a raise to be fresh. */
	public static final int FRESH_TICKS = 6, REFRESH_GAP_TICKS = 12;
	/** A fresh pane's return speed and what a returned projectile lays, fresh and not. */
	public static final double FRESH_SPEED = 1.5D;
	public static final int RETURNED_ILLUMINATED = 120, FRESH_RETURNED_ILLUMINATED = 240;
	/** How long a returned projectile is remembered as the pane's. */
	public static final int RETURN_MEMORY_TICKS = 100;
	/** The glare on a melee striker: blindness, a push with no damage, Illuminated, and the gap before it glares again. */
	public static final int GLARE_BLIND_TICKS = 30, GLARE_ILLUMINATED = 120, GLARE_LOCKOUT = 10;
	public static final double GLARE_KNOCKBACK = 0.4D;
	/** How fast the caster walks behind the pane. */
	public static final double PACE = 0.7D;
	/** The upkeep: this much every this many ticks, the first at the raise. */
	public static final double UPKEEP_ML = 2.0D;
	public static final int UPKEEP_CADENCE = 10;
	/** Each return's price, paid as one pulse of the pane, its band read at this cadence. */
	public static final double RETURN_ML = 5.0D;
	public static final int RETURN_CADENCE = 10;
	/** Ticks a pane dropped dry cannot be raised again. */
	public static final int DRY_LOCKOUT = 10;
	/** The drop an arrow takes each tick, aimed for when a return is sent back at its shooter. */
	public static final double ARROW_GRAVITY = 0.05D;

	// ── Cues (ManipulationVisuals: SPECULAR_PANE keyed to the caster, PANE_RETURN as two bursts) ──

	/** The raised pane's cue: its count. A zero-life cue retires it. */
	public static final int CUE_RAISED = 1, CUE_FRESH = 2, CUE_STRUCK = 3;
	/** How long each raised cue lives before the next upkeep refreshes it. */
	public static final int CUE_TICKS = UPKEEP_CADENCE + 6;
	/** A return's two legs, its count: the incoming leg, the outgoing leg; plus flags. */
	public static final int RETURN_IN = 1, RETURN_OUT = 2, RETURN_FRESH = 4, RETURN_AIMED = 8;
	/** How long a return's cue lives, and how far each leg is drawn. */
	public static final int RETURN_CUE_TICKS = 8;
	public static final double RETURN_IN_LENGTH = 2.5D, RETURN_OUT_LENGTH = 4.0D;
	/** Look phases: the raise, the struck flare, the lower. */
	public static final int RAISE_TICKS = 3, STRUCK_TICKS = 6, LOWER_TICKS = 5;

	private SpecularPaneRules() {
	}

	/** The pane's plane: its centre, its normal (the way it faces), and its right and up axes. */
	public record Pane(Vec3 centre, Vec3 normal, Vec3 right, Vec3 up) {
		/** The pane held before {@code eye}, facing {@code normal}. */
		public static Pane of(Vec3 eye, Vec3 normal) {
			Vec3 n = unit(normal, new Vec3(0.0D, 0.0D, 1.0D));
			Vec3 right = n.cross(new Vec3(0.0D, 1.0D, 0.0D));
			right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
			Vec3 up = right.cross(n).normalize();
			return new Pane(eye.add(n.scale(REACH)).subtract(up.scale(DROP)), n, right, up);
		}
	}

	/**
	 * Whether a projectile at {@code from} moving {@code motion} this tick crosses the pane's rectangle, grown by
	 * {@code margin} (half its own width): it moves against the pane's normal, starts in front and ends on or behind it,
	 * and meets the plane inside the rectangle.
	 */
	public static boolean crosses(Pane pane, Vec3 from, Vec3 motion, double margin) {
		double toward = motion.dot(pane.normal());
		if (toward >= 0.0D) return false;
		double start = from.subtract(pane.centre()).dot(pane.normal());
		double end = from.add(motion).subtract(pane.centre()).dot(pane.normal());
		if (start < 0.0D || end > 0.0D) return false;
		Vec3 hit = contact(pane, from, motion);
		Vec3 offset = hit.subtract(pane.centre());
		return Math.abs(offset.dot(pane.right())) <= HALF_WIDTH + margin && Math.abs(offset.dot(pane.up())) <= HALF_HEIGHT + margin;
	}

	/** Where a path from {@code from} along {@code motion} meets the pane's plane (the start when it runs along it). */
	public static Vec3 contact(Pane pane, Vec3 from, Vec3 motion) {
		double toward = motion.dot(pane.normal());
		if (Math.abs(toward) < 1.0E-9D) return from;
		double t = pane.centre().subtract(from).dot(pane.normal()) / toward;
		return from.add(motion.scale(t));
	}

	/** How far from the caster's eye a projectile of {@code speed} a tick may be and still cross the pane next tick. */
	public static double searchRadius(double speed) {
		return REACH + Math.max(0.0D, speed) + SEARCH_SLACK;
	}

	/** Whether {@code toward} (from the caster back to where a blow came from) lies within the pane's front arc. */
	public static boolean inFrontArc(Vec3 normal, Vec3 toward) {
		if (toward.lengthSqr() < 1.0E-8D || normal.lengthSqr() < 1.0E-8D) return true;
		return normal.normalize().dot(toward.normalize()) >= Math.cos(Math.toRadians(ARC_DEGREES)) - 1.0E-9D;
	}

	/** Light off a mirror: {@code v} reflected about the unit normal {@code n}, {@code r = v - 2(v . n)n}. */
	public static Vec3 reflect(Vec3 v, Vec3 n) {
		Vec3 unit = unit(n, n);
		return v.subtract(unit.scale(2.0D * v.dot(unit)));
	}

	/**
	 * The velocity that sends a projectile from {@code from} back at {@code target} at {@code speed}, aimed a little high
	 * for the drop {@code gravity} a tick takes from it on the way.
	 */
	public static Vec3 aimAt(Vec3 from, Vec3 target, double speed, double gravity) {
		Vec3 to = target.subtract(from);
		double ticks = speed <= 1.0E-6D ? 0.0D : to.length() / speed;
		Vec3 aimed = to.add(0.0D, gravity * ticks * (ticks + 1.0D) * 0.5D, 0.0D);
		return unit(aimed, to).scale(speed);
	}

	/** The pane's facing turned from {@code current} toward {@code look} by at most {@link #TURN_DEGREES}. */
	public static Vec3 turn(Vec3 current, Vec3 look) {
		Vec3 from = unit(current, look);
		Vec3 to = unit(look, from);
		double cos = Math.max(-1.0D, Math.min(1.0D, from.dot(to)));
		double angle = Math.acos(cos);
		double max = Math.toRadians(TURN_DEGREES);
		if (angle <= max) return to;
		Vec3 axis = from.cross(to);
		if (axis.lengthSqr() < 1.0E-9D) {
			// Straight behind: turn about the world's up, or about east when facing straight up or down.
			axis = Math.abs(from.y) > 0.99D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
		}
		axis = axis.normalize();
		// Rodrigues: from rotated by max about axis.
		return from.scale(Math.cos(max)).add(axis.cross(from).scale(Math.sin(max)))
				.add(axis.scale(axis.dot(from) * (1.0D - Math.cos(max)))).normalize();
	}

	/**
	 * Whether the pane is fresh {@code sinceRaise} ticks after its raise: inside {@link #FRESH_TICKS}, and the raise came
	 * at least {@link #REFRESH_GAP_TICKS} after the last lower ({@code lowerToRaise} under 0 when it was never lowered).
	 */
	public static boolean fresh(long sinceRaise, long lowerToRaise) {
		return sinceRaise >= 0L && sinceRaise < FRESH_TICKS && (lowerToRaise < 0L || lowerToRaise >= REFRESH_GAP_TICKS);
	}

	/** A returned projectile's speed: kept, or quickened by a fresh pane. */
	public static double returnSpeed(double speed, boolean fresh) {
		return speed * (fresh ? FRESH_SPEED : 1.0D);
	}

	/** What a returned projectile lays on what it strikes. */
	public static int returnedIlluminated(boolean fresh) {
		return fresh ? FRESH_RETURNED_ILLUMINATED : RETURNED_ILLUMINATED;
	}

	/** Whether the upkeep falls due {@code sinceUpkeep} ticks after the last. */
	public static boolean upkeepDue(long sinceUpkeep) {
		return sinceUpkeep >= UPKEEP_CADENCE;
	}

	/** Whether a striker glared at {@code last} (under 0 for never) may be glared again at {@code now}. */
	public static boolean glareReady(long last, long now) {
		return last < 0L || now - last >= GLARE_LOCKOUT;
	}

	/** A return's cue count for one leg. */
	public static int returnCue(boolean outgoing, boolean fresh, boolean aimed) {
		return (outgoing ? RETURN_OUT : RETURN_IN) | (fresh ? RETURN_FRESH : 0) | (aimed ? RETURN_AIMED : 0);
	}

	private static Vec3 unit(Vec3 v, Vec3 fallback) {
		if (v.lengthSqr() > 1.0E-12D) return v.normalize();
		return fallback.lengthSqr() > 1.0E-12D ? fallback.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
	}
}

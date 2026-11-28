package com.vincenthuto.hemomancy.common.manipulation.animus;

import net.minecraft.world.phys.Vec3;

/**
 * Blood Binding's heave as plain numbers (blood moveset, stage 3): the accent during a binding hold tears every bound
 * body loose and reels it in to a fan of landing points before the caster's feet, where it arrives Pressured and
 * staggered. A body Animus's mass may not move ({@link AnimusMassRules}) is hit where it stands and tugged once. One
 * heave a hold; the bind holds nothing more until the heavy is let go. Every number is a first value.
 */
public final class BloodBindingHeaveRules {
	/** The hold must have held a body this long before the heave answers. */
	public static final int MIN_BOUND_TICKS = 10;
	/** The heave costs this many of the binding form's pulses, at once. */
	public static final int PRICE_PULSES = 3;
	/** Ticks before the next heave. */
	public static final int COOLDOWN_TICKS = 40;
	/** Blocks a tick a reeled body travels. */
	public static final double REEL_SPEED = 0.8D;
	/** A reeled body has arrived this close to its point. */
	public static final double ARRIVE_DISTANCE = 0.6D;
	/** A reeled body that moved less than this in a tick was stopped (a wall, another body): it arrives where it is. */
	public static final double STALL_DISTANCE = 0.1D;
	/** Every reeled body arrives by this tick, wherever it stands. */
	public static final int REEL_TICKS = 12;
	/** A body further than this from the caster in flight is let go. */
	public static final double LOST_DISTANCE = 24.0D;
	/** The arrival's hit, times Crimson Mastery. */
	public static final double ARRIVAL_DAMAGE = 1.0D;
	/** The one impulse a body the mass may not move gets toward the caster; a boss half of it. */
	public static final double TUG = 0.7D;
	public static final double BOSS_TUG = 0.35D;
	/** How long the cue of a tugged body's cord lasts, and a reeled one's after its flight. */
	public static final int SNAP_TICKS = 4;
	/** The landing fan: the first row's distance out and angles, then the second row's. */
	public static final double NEAR_ROW = 1.5D;
	public static final double FAR_ROW = 2.5D;
	private static final double[] NEAR_ANGLES = {0.0D, 30.0D, -30.0D, 60.0D, -60.0D};
	private static final double[] FAR_ANGLES = {15.0D, -15.0D, 45.0D, -45.0D};
	/** The fan's points: enough for a lattice's eight and one more. */
	public static final int LANDINGS = NEAR_ANGLES.length + FAR_ANGLES.length;

	private BloodBindingHeaveRules() {
	}

	/** Whether the heave answers: a body held long enough, the heave off its cooldown, and none already this hold. */
	public static boolean mayHeave(int boundTicks, boolean onCooldown, boolean heavedThisHold) {
		return boundTicks >= MIN_BOUND_TICKS && !onCooldown && !heavedThisHold;
	}

	/** The heave's price: {@link #PRICE_PULSES} of the form's pulse. */
	public static double price(double formPulsePrice) {
		return PRICE_PULSES * Math.max(0.0D, formPulsePrice);
	}

	/** The span over which the heave's Temper band is read: as many seconds as the pulses it costs. */
	public static int priceCadence(int formCadence) {
		return PRICE_PULSES * Math.max(1, formCadence);
	}

	/**
	 * The {@code index}th landing point, offset from the caster's feet, for a flat look of {@code yawDegrees} (Minecraft's
	 * yaw: 0 faces +z). The first lands {@link #NEAR_ROW} straight out; the rest fan out at 30 and 60 degrees, then a
	 * second row at {@link #FAR_ROW}. An index past the fan reuses it.
	 */
	public static Vec3 landing(int index, float yawDegrees) {
		int i = Math.floorMod(index, LANDINGS);
		double distance = i < NEAR_ANGLES.length ? NEAR_ROW : FAR_ROW;
		double angle = i < NEAR_ANGLES.length ? NEAR_ANGLES[i] : FAR_ANGLES[i - NEAR_ANGLES.length];
		double radians = Math.toRadians(yawDegrees + angle);
		return new Vec3(-Math.sin(radians) * distance, 0.0D, Math.cos(radians) * distance);
	}

	/** One tick's reel from {@code from} toward {@code to}: {@link #REEL_SPEED}, never past the point. */
	public static Vec3 reel(Vec3 from, Vec3 to) {
		Vec3 gap = to.subtract(from);
		double distance = gap.length();
		if (distance < 1.0E-6D) return Vec3.ZERO;
		return gap.scale(Math.min(REEL_SPEED, distance) / distance);
	}

	/**
	 * Whether a body in flight has arrived: within {@link #ARRIVE_DISTANCE} of its point, stopped (moved less than
	 * {@link #STALL_DISTANCE} after its first tick of flight), or at {@link #REEL_TICKS}.
	 */
	public static boolean arrived(double distanceToPoint, double movedLastTick, int flightTicks) {
		if (distanceToPoint <= ARRIVE_DISTANCE || flightTicks >= REEL_TICKS) return true;
		return flightTicks > 1 && movedLastTick < STALL_DISTANCE;
	}

	/** The tug's strength on a body the mass may not move. */
	public static double tug(boolean boss) {
		return boss ? BOSS_TUG : TUG;
	}

	/** Whether a body in flight is let go: dead, gone from the level, or too far from the caster. */
	public static boolean lost(boolean alive, boolean sameLevel, double distanceToCaster) {
		return !alive || !sameLevel || distanceToCaster > LOST_DISTANCE;
	}
}

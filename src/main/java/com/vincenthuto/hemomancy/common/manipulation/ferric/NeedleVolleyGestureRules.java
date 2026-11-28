package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;

/**
 * The needle family's heavy (blood moveset, stage 3), as plain numbers: Blood Shot's hold shape, a quick release that
 * fires a burst (or the chosen Fan), a hold that gathers a volley from the quick-release window on, and a release that
 * homes on needled bodies. No Minecraft types beyond the shared tuning, so it can be tested on the JVM.
 */
public final class NeedleVolleyGestureRules {
	/** What a release does. */
	public enum Release {
		/** A quick release: the burst, or the fan when the Fan is the family's chosen variant. */
		BURST,
		FAN,
		/** A release of the hold: every hovering needle loosed. */
		VOLLEY
	}

	/** The burst: needles, cone (degrees either side), speed, base damage, price and cooldown. */
	public static final int BURST_NEEDLES = 5;
	public static final float BURST_CONE = 6.0F, BURST_SPEED = 6.0F;
	public static final double BURST_BASE = 0.4D, BURST_PRICE = 50.0D;
	/** The fan: needles across a flat arc (degrees, whole), speed, base damage and price. */
	public static final int FAN_NEEDLES = 7;
	public static final float FAN_ARC = 50.0F, FAN_SPEED = 6.0F;
	public static final double FAN_BASE = 0.4D, FAN_PRICE = 60.0D;
	/** Both quick releases share this cooldown. */
	public static final int GESTURE_COOLDOWN_TICKS = 40;

	/** The hold: a needle a pulse, the first at the quick-release window, up to six; a full volley costs nothing to hold. */
	public static final int HOLD_CADENCE = 10;
	public static final int MAX_NEEDLES = 6;
	public static final double HOLD_PRICE = 17.5D;
	/** Hold needles before the Lance: plain forged needles. */
	public static final double PLAIN_BASE = 0.5D;
	public static final float PLAIN_SPEED = 7.0F;
	/** With the Lance: barbed, piercing. */
	public static final double LANCE_BASE = 0.75D;
	public static final float LANCE_SPEED = 8.0F;
	public static final byte LANCE_PIERCE = 3;

	/** A released volley homes on a needled body within this cone of the aim (degrees) and range, turning at most this a tick. */
	public static final double HOMING_CONE = 8.0D, HOMING_RANGE = 24.0D, HOMING_TURN = 6.0D;

	private NeedleVolleyGestureRules() {
	}

	/** Whether a hold let go after {@code heldTicks} is the quick release (the shared window). */
	public static boolean quickRelease(int heldTicks) {
		return MovesetTuning.quickRelease(heldTicks);
	}

	/** What letting go after {@code heldTicks} does, with the Fan chosen or not. */
	public static Release release(int heldTicks, boolean fanChosen) {
		if (quickRelease(heldTicks)) return fanChosen ? Release.FAN : Release.BURST;
		return Release.VOLLEY;
	}

	/**
	 * Whether the hold forms a needle on its {@code heldTicks}-th tick: the first at the end of the quick-release window,
	 * then one every {@link #HOLD_CADENCE}, while fewer than {@link #MAX_NEEDLES} hover.
	 */
	public static boolean formsNeedle(int heldTicks, int hovering) {
		int first = MovesetTuning.get().quickReleaseTicks();
		return hovering < MAX_NEEDLES && heldTicks >= first && (heldTicks - first) % HOLD_CADENCE == 0;
	}

	/** One hovering needle's base damage, with the Lance unlocked or not. */
	public static double holdBase(boolean lance) {
		return lance ? LANCE_BASE : PLAIN_BASE;
	}

	/** One hovering needle's speed. */
	public static float holdSpeed(boolean lance) {
		return lance ? LANCE_SPEED : PLAIN_SPEED;
	}

	/** A needle's hit, as an arrow lands it: speed times base, rounded up, times nothing else. */
	public static double hit(double base, double speed) {
		return Math.ceil(base * speed);
	}

	/** Damage a second of holding and loosing at mastery 1: a full volley of six every six pulses. */
	public static double holdDamagePerSecond(boolean lance) {
		return hit(holdBase(lance), holdSpeed(lance)) * 20.0D / HOLD_CADENCE;
	}

	/** Damage a second of bursting at mastery 1: five needles every cooldown. */
	public static double burstDamagePerSecond() {
		return hit(BURST_BASE, BURST_SPEED) * BURST_NEEDLES * 20.0D / GESTURE_COOLDOWN_TICKS;
	}

	/** The yaw offset of needle {@code index} of the fan, across its flat arc. */
	public static float fanYaw(int index) {
		if (FAN_NEEDLES <= 1) return 0.0F;
		return -FAN_ARC / 2.0F + FAN_ARC * index / (FAN_NEEDLES - 1);
	}

	/**
	 * Turns a flight direction toward a target by at most {@code maxDegrees}: unit vectors {x, y, z} in, a unit vector
	 * out.
	 */
	public static double[] turnToward(double[] heading, double[] toTarget, double maxDegrees) {
		double[] a = unit(heading);
		double[] b = unit(toTarget);
		double dot = Math.max(-1.0D, Math.min(1.0D, a[0] * b[0] + a[1] * b[1] + a[2] * b[2]));
		double angle = Math.acos(dot);
		double max = Math.toRadians(Math.max(0.0D, maxDegrees));
		if (angle <= max || angle < 1.0E-9D) return b;
		double t = max / angle;
		// Spherical interpolation from a toward b by the share the turn allows.
		double sin = Math.sin(angle);
		double wa = Math.sin((1.0D - t) * angle) / sin, wb = Math.sin(t * angle) / sin;
		return unit(new double[] {a[0] * wa + b[0] * wb, a[1] * wa + b[1] * wb, a[2] * wa + b[2] * wb});
	}

	/** The angle in degrees between two directions. */
	public static double degreesBetween(double[] a, double[] b) {
		double[] x = unit(a), y = unit(b);
		return Math.toDegrees(Math.acos(Math.max(-1.0D, Math.min(1.0D, x[0] * y[0] + x[1] * y[1] + x[2] * y[2]))));
	}

	private static double[] unit(double[] v) {
		double length = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
		return length < 1.0E-12D ? new double[] {0.0D, 0.0D, 0.0D} : new double[] {v[0] / length, v[1] / length, v[2] / length};
	}
}

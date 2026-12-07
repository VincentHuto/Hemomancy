package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import net.minecraft.world.phys.Vec3;

/**
 * Flammeus blood woken (ground blood, stage 2): its numbers and the pure maths of its three reactions. Slight turns the
 * pool to crimson flame that burns what stands in it; middle spurts jets of flame at the near; major bursts, and throws
 * orbs that stick to their bodies as napalm. The flame is drawn, never a block.
 */
public final class FlammeusWakingRules {
	private FlammeusWakingRules() {
	}

	/** Slight: how long the pool burns, how often it burns what stands in it, and what each burn does. */
	public static final int FLAME_TICKS = 100;
	public static final int FLAME_BURN_GAP = 20;
	public static final float FLAME_DAMAGE = 1.0F;
	public static final int FLAME_SEARING_TICKS = 80;

	/** Middle: how many jets, how far each reaches, how wide its cone is (half the angle, in degrees) and what it does. */
	public static final int SPURTS = 2;
	public static final double SPURT_RANGE = 4.0D;
	public static final double SPURT_HALF_ANGLE = 25.0D;
	public static final float SPURT_DAMAGE = 3.0F;
	public static final int SPURT_SEARING_TICKS = 80;
	/** A jet that is not aimed rises off the surface at least this far, and at most {@link #SPURT_MOST_RISE}, in degrees. */
	public static final double SPURT_LEAST_RISE = 25.0D;
	public static final double SPURT_MOST_RISE = 65.0D;

	/** Major: the burst's reach, the orbs' pace and life, and how long and how often what they stick to burns. */
	public static final double BURST_REACH = 2.5D;
	public static final double ORB_SPEED = 0.45D;
	public static final int ORB_LIFE_TICKS = 60;
	/** An orb sticks once it is this near its body's box. */
	public static final double ORB_STICK_REACH = 0.3D;
	/** How sharply an orb turns toward its body each tick: the share of its heading given to the body's direction. */
	public static final double ORB_STEER = 0.3D;
	/** An orb leaves the pool rising this much for each block it heads out. */
	public static final double ORB_LIFT = 0.8D;
	public static final int NAPALM_TICKS = 120;
	public static final int NAPALM_GAP = 20;

	/** How long each look lasts on a client. */
	public static final int TURN_LOOK_TICKS = 16, TOUCH_LOOK_TICKS = 14, SPURT_LOOK_TICKS = 18, BURST_LOOK_TICKS = 28;

	/** The burst's own damage, half of the major reaction's {@link SympathyRules#majorDamage} for a pool of {@code ml}. */
	public static float burstDamage(float ml) {
		return SympathyRules.majorDamage(ml) * 0.5F;
	}

	/** One napalm pulse: the other half of the major reaction's damage, shared over the burn's pulses. */
	public static float napalmPulse(float ml) {
		return (SympathyRules.majorDamage(ml) - burstDamage(ml)) / pulses();
	}

	/** How many times napalm burns its body. */
	public static int pulses() {
		return NAPALM_TICKS / NAPALM_GAP;
	}

	/** Whether {@code toBody}, from a jet's mouth, lies inside the cone of a jet along {@code aim} reaching a body of {@code halfWidth}. */
	public static boolean inSpurt(Vec3 aim, Vec3 toBody, double halfWidth) {
		double distance = toBody.length();
		if (distance > SPURT_RANGE + halfWidth) return false;
		if (distance <= halfWidth) return true;
		double cos = aim.normalize().dot(toBody.scale(1.0D / distance));
		// A body near the mouth fills more of the cone: its half width widens the angle it can be met at.
		double allowed = Math.toRadians(SPURT_HALF_ANGLE) + Math.atan(halfWidth / distance);
		return cos >= Math.cos(Math.min(Math.PI, allowed));
	}

	/**
	 * An unaimed jet's heading off a surface facing {@code normal}, whose plane runs along {@code u} and {@code w}:
	 * {@code turn01} picks its way round the plane, {@code rise01} how steeply it rises off it.
	 */
	public static Vec3 spurtHeading(Vec3 normal, Vec3 u, Vec3 w, double turn01, double rise01) {
		double turn = turn01 * Math.PI * 2.0D;
		double rise = Math.toRadians(SPURT_LEAST_RISE + (SPURT_MOST_RISE - SPURT_LEAST_RISE) * rise01);
		Vec3 along = u.scale(Math.cos(turn)).add(w.scale(Math.sin(turn)));
		return normal.scale(Math.sin(rise)).add(along.scale(Math.cos(rise))).normalize();
	}

	/** An orb's heading the tick after {@code heading}, turned toward {@code toBody}, at {@link #ORB_SPEED}. */
	public static Vec3 steer(Vec3 heading, Vec3 toBody) {
		if (toBody.lengthSqr() < 1.0E-8D) return heading;
		Vec3 turned = heading.normalize().scale(1.0D - ORB_STEER).add(toBody.normalize().scale(ORB_STEER));
		return (turned.lengthSqr() < 1.0E-8D ? toBody : turned).normalize().scale(ORB_SPEED);
	}

	/** An orb's first heading, out of a pool facing {@code normal} toward a body {@code toBody} away, lifted as it leaves. */
	public static Vec3 launch(Vec3 normal, Vec3 toBody) {
		Vec3 out = toBody.lengthSqr() < 1.0E-8D ? normal : toBody.normalize();
		return out.add(normal.scale(ORB_LIFT)).add(0.0D, ORB_LIFT * 0.5D, 0.0D).normalize().scale(ORB_SPEED);
	}

	// ── The looks' cues ──

	/** {@code WOKEN_FLAME}'s count for the turn, by the pool's facing (its 3D data value): 1 to 6. */
	public static int turnCue(int facing) {
		return 1 + Math.floorMod(facing, 6);
	}

	/** {@code WOKEN_FLAME}'s count for a turned pool burning a body standing in it. */
	public static final int TOUCH_CUE = 7;

	/** Whether a {@code WOKEN_FLAME} count is a body's burn rather than the turn. */
	public static boolean touchCue(int count) {
		return count == TOUCH_CUE;
	}

	/** The facing (its 3D data value) a turn's or a burst's count carries. */
	public static int facingOf(int count) {
		return Math.floorMod(count - 1, 6);
	}
}

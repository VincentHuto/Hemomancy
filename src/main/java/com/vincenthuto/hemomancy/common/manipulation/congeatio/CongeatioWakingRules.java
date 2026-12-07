package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Congeatio blood woken (ground blood, stage 3): its numbers and the pure maths of its three reactions. Slight glazes the
 * pool to a slick: an enemy on it keeps its way and cannot stop or turn sharply while it stays on it; middle sends frost
 * climbing the two nearest enemies, a level of Rime and a wound each; major sends a frost front out from the pool, which
 * wounds and rimes each enemy it passes and sets solid a body it brings to three levels. No ice is laid: the slick and
 * the front are the pool's own.
 */
public final class CongeatioWakingRules {
	private CongeatioWakingRules() {
	}

	/** Slight: how long the pool lies glazed. */
	public static final int GLAZE_TICKS = 100;
	/** The share of its last tick's way a body on the slick keeps. */
	public static final double SLIDE_KEEP = 0.96D;
	/** The most a body on the slick turns its way in a tick, in degrees. */
	public static final double SLIDE_TURN_DEGREES = 8.0D;
	/** A body moving less than this (blocks a tick) has its footing; the slick carries nothing that stands still. */
	public static final double SLIDE_LEAST = 0.03D;
	/** The slick never carries a body faster than this, blocks a tick. */
	public static final double SLIDE_MOST = 0.6D;

	/** Middle: how many bodies the frost climbs, and what it deals and lays. */
	public static final int CLIMBED = 2;
	public static final float CLIMB_DAMAGE = 3.0F;
	public static final int CLIMB_RIME_TICKS = 120;
	public static final int CLIMB_RIME_LEVELS = 1;

	/** Major: how long the frost front takes to run out to {@link #FRONT_REACH}, what a passed body takes, how long it is set. */
	public static final int FRONT_TICKS = 30;
	public static final double FRONT_REACH = SympathyRules.REACH;
	public static final int FRONT_RIME_TICKS = 120;
	public static final int FRONT_RIME_LEVELS = 1;
	public static final int SET_TICKS = 60;

	/** The most slicks and fronts one spiller keeps at once; past it the oldest is let go. */
	public static final int MOST_SLICKS = 8;
	public static final int MOST_FRONTS = 8;

	/** How long each look lasts on a client. */
	public static final int TURN_LOOK_TICKS = 20, CLIMB_LOOK_TICKS = 40, FRONT_LOOK_TICKS = FRONT_TICKS + 24;

	/**
	 * A body's way the tick after it moved {@code moved} (blocks, across the ground) wanting {@code wanted} (its own motion
	 * now): it keeps {@link #SLIDE_KEEP} of its way, or what it wants if that is more, turned toward what it wants by at
	 * most {@link #SLIDE_TURN_DEGREES}, never past {@link #SLIDE_MOST}. Null when it moved less than
	 * {@link #SLIDE_LEAST}: it has its footing.
	 */
	@Nullable
	public static Vec3 slide(Vec3 moved, Vec3 wanted) {
		Vec3 way = new Vec3(moved.x, 0.0D, moved.z);
		double speed = way.length();
		if (speed < SLIDE_LEAST) return null;
		Vec3 want = new Vec3(wanted.x, 0.0D, wanted.z);
		double heading = Math.atan2(way.z, way.x);
		if (want.lengthSqr() > 1.0E-8D) {
			double turn = Math.atan2(want.z, want.x) - heading;
			turn = Math.atan2(Math.sin(turn), Math.cos(turn));
			double most = Math.toRadians(SLIDE_TURN_DEGREES);
			heading += Math.max(-most, Math.min(most, turn));
		}
		double next = Math.min(SLIDE_MOST, Math.max(speed * SLIDE_KEEP, want.length()));
		return new Vec3(Math.cos(heading) * next, 0.0D, Math.sin(heading) * next);
	}

	/** How far the frost front has run, {@code age} ticks out of its pool: fast at first, slowing to {@link #FRONT_REACH}. */
	public static double front(double age) {
		double t = Math.max(0.0D, Math.min(1.0D, age / FRONT_TICKS));
		return FRONT_REACH * (1.0D - (1.0D - t) * (1.0D - t));
	}

	/** What the front deals a body it passes, from a pool of {@code ml}: the whole of the major reaction's damage. */
	public static float frontDamage(float ml) {
		return SympathyRules.majorDamage(ml);
	}

	// ── The looks' cues ──

	/** The turn's and the front's count, by the pool's facing (its 3D data value): 1 to 6. */
	public static int facingCue(int facing) {
		return 1 + Math.floorMod(facing, 6);
	}

	/** The facing (its 3D data value) a turn's or a front's count carries. */
	public static int facingOf(int count) {
		return Math.floorMod(count - 1, 6);
	}
}

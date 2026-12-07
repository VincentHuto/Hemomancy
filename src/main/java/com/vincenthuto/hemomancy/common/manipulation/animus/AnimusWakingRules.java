package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import net.minecraft.world.phys.Vec3;

/**
 * Animus blood woken (ground blood, stage 3): its numbers and the pure maths of its three reactions. Slight turns the
 * pool into a beating heart-bed that lays Pressure on what stands in it; middle throws tendons that seize the two nearest
 * enemies and reel them together (the reel is Blood Binding's heave's maths, at its own pace); major tears a crawling
 * heart loose for the nearest enemy under Pressure, which ruptures on arrival and spends the Pressure.
 */
public final class AnimusWakingRules {
	private AnimusWakingRules() {
	}

	/** Slight: how long the pool beats, how often a beat presses what stands in it, and how long that Pressure lasts. */
	public static final int BEAT_TICKS = 100;
	public static final int BEAT_GAP = 20;
	public static final int BEAT_PRESSURE_TICKS = 100;

	/** Middle: how many bodies the tendons seize, what the seizing does, and the reel's pace and limits. */
	public static final int TENDONS = 2;
	public static final float SEIZE_DAMAGE = 3.0F;
	/** Blocks a tick a reeled body travels (the heave reels at 0.8; a pool's tendons are slower). */
	public static final double REEL_SPEED = 0.4D;
	/** The tendons take hold for this many ticks before they haul. */
	public static final int GRIP_TICKS = 5;
	/** A reeled body has arrived this close to its point. */
	public static final double ARRIVE_DISTANCE = 0.4D;
	/** A reeled body that moved less than this in a tick was stopped (a wall, another body): it arrives where it is. */
	public static final double STALL_DISTANCE = 0.05D;
	/** Every reeled body arrives by this tick of its reel (the grip counted), wherever it stands. */
	public static final int REEL_TICKS = 20;
	/** Two bodies reeled together stop this far apart, past the touching of their boxes. */
	public static final double MEET_GAP = 0.05D;

	/** Major: the crawling heart's pace and life, and how near its body's box it must come to rupture. */
	public static final double HEART_SPEED = 0.28D;
	public static final int HEART_LIFE_TICKS = 60;
	public static final double HEART_REACH = 0.3D;
	/** A heart crawls this high over the ground, toward this share of its body's height. */
	public static final double HEART_LIFT = 0.25D;

	/** The most reeled bodies and crawling hearts one spiller keeps at once; past it the oldest is let go. */
	public static final int MOST_REELS = 8;
	public static final int MOST_HEARTS = 8;

	/** How long each look lasts on a client. */
	public static final int TURN_LOOK_TICKS = 18, TOUCH_LOOK_TICKS = 14, TENDON_LOOK_TICKS = REEL_TICKS + 10,
			SNAP_LOOK_TICKS = 8, RUPTURE_LOOK_TICKS = 28;

	/** What a heart's rupture deals a body under {@code levels} of Pressure, from a pool of {@code ml}. */
	public static float rupture(float ml, int levels) {
		return SympathyRules.majorDamage(ml) + SchoolStateRules.ruptureDamage(levels);
	}

	/**
	 * Where a reeled body at {@code body} stops: {@code apart} short of {@code meet} (its own half width, and its
	 * partner's when it is reeled to a body that stays) and {@link #MEET_GAP} more, on the side it comes from, at its own
	 * height.
	 */
	public static Vec3 stand(Vec3 meet, Vec3 body, double apart) {
		Vec3 back = new Vec3(body.x - meet.x, 0.0D, body.z - meet.z);
		double distance = back.length();
		double stop = Math.max(0.0D, apart) + MEET_GAP;
		if (distance <= stop) return new Vec3(body.x, body.y, body.z);
		Vec3 point = meet.add(back.scale(stop / distance));
		return new Vec3(point.x, body.y, point.z);
	}

	/** Where two bodies reeled together meet: halfway, or at {@code a} when it cannot be moved. */
	public static Vec3 meeting(Vec3 a, Vec3 b, boolean aMovable) {
		return aMovable ? a.add(b).scale(0.5D) : a;
	}

	/** One tick's reel from {@code from} toward {@code to}: {@link #REEL_SPEED}, never past the point. */
	public static double reelSpeed(Vec3 from, Vec3 to) {
		return Math.min(REEL_SPEED, from.distanceTo(to));
	}

	/**
	 * Whether a reeled body has arrived: within {@link #ARRIVE_DISTANCE} of its point, stopped (moved less than
	 * {@link #STALL_DISTANCE} after its second tick of hauling), or at {@link #REEL_TICKS}.
	 */
	public static boolean arrived(double distanceToPoint, double movedLastTick, int reelTicks) {
		if (distanceToPoint <= ARRIVE_DISTANCE || reelTicks >= REEL_TICKS) return true;
		return reelTicks > GRIP_TICKS + 2 && movedLastTick < STALL_DISTANCE;
	}

	/** Whether the tendons still only hold, {@code reelTicks} into the reel, and have not begun to haul. */
	public static boolean gripping(int reelTicks) {
		return reelTicks <= GRIP_TICKS;
	}

	/** A heart's place the tick after {@code at}, crawling toward {@code toward} at {@link #HEART_SPEED}, never past it. */
	public static Vec3 crawl(Vec3 at, Vec3 toward) {
		Vec3 gap = toward.subtract(at);
		double distance = gap.length();
		if (distance < 1.0E-6D) return at;
		return at.add(gap.scale(Math.min(HEART_SPEED, distance) / distance));
	}

	/** Where a heart crawls to on a body standing at {@code feet}, {@code height} tall: low on it, where it can climb. */
	public static Vec3 heartAim(Vec3 feet, double height) {
		return feet.add(0.0D, Math.min(HEART_LIFT, height * 0.5D), 0.0D);
	}

	// ── The looks' cues ──

	/** The turn's and the tendons' count, by the pool's facing (its 3D data value): 1 to 6. */
	public static int facingCue(int facing) {
		return 1 + Math.floorMod(facing, 6);
	}

	/** {@code WOKEN_PULSE}'s count for a turned pool pressing a body standing in it. */
	public static final int TOUCH_CUE = 7;

	/** Whether a {@code WOKEN_PULSE} count is a body pressed rather than the turn. */
	public static boolean touchCue(int count) {
		return count == TOUCH_CUE;
	}

	/** {@code WOKEN_TENDON}'s count once its reel is over: the tendon tears from the pool and draws back into its body. */
	public static int snapCue(int facing) {
		return facingCue(facing) + 6;
	}

	/** Whether a {@code WOKEN_TENDON} count is the tendon snapping rather than holding. */
	public static boolean snapping(int count) {
		return count > 6;
	}

	/** The facing (its 3D data value) a turn's, a tendon's or a heart's count carries. */
	public static int facingOf(int count) {
		return Math.floorMod(count - 1, 6);
	}

	/** A heart's count: its pool's facing and a seed, so two hearts from one pool crawl apart. */
	public static int heartCue(int facing, int seed) {
		return facingCue(facing) + 6 * Math.floorMod(seed, 1000);
	}

	/** The seed a heart's count carries. */
	public static int heartSeed(int count) {
		return Math.floorMod(count - 1, 6000) / 6;
	}
}

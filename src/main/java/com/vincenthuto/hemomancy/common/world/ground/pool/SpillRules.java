package com.vincenthuto.hemomancy.common.world.ground.pool;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * What a Harbinger's violence spills (ground blood, stage 1): the chance of each source, how much blood it leaves, and
 * how a hit throws its drops. Pure; {@code BloodSpills} rolls and lands them.
 */
public final class SpillRules {
	private SpillRules() {
	}

	/** A creature killed with the kill credited to a Harbinger. */
	public static final float KILL_CHANCE = 0.35F;
	/** A body hit by a Harbinger, or a Harbinger hurt by anything. */
	public static final float HIT_CHANCE = 0.17F;
	/** A body at Blood Loss II or worse, checked every {@link #BLEED_CHECK_TICKS}. */
	public static final float BLEED_CHANCE = 0.25F;
	/** A Harbinger's paid cast. */
	public static final float CAST_CHANCE = 0.10F;
	/** What one drip leaves. */
	public static final float BLEED_ML = 4.0F;
	public static final int BLEED_CHECK_TICKS = 40;
	/** One body rolls for a hit at most once in this many ticks, so a many-pulse move cannot flood the floor. */
	public static final int HIT_ROLL_GAP_TICKS = 10;
	/** One player rolls for a cast at most once in this many ticks (held pulses roll once a second). */
	public static final int CAST_ROLL_GAP_TICKS = 20;
	/** A bleeding body credits its drip to the last Harbinger who hurt it within this many ticks. */
	public static final int BLEED_CREDIT_TICKS = 600;
	/** The farthest a drop is thrown, in blocks across the ground. */
	public static final double MAX_THROW = 6.0D;
	/** A thrown drop's fall, in blocks per tick per tick. */
	public static final double DROP_GRAVITY = 0.08D;
	/** The longest a drop is traced before it is lost (a fall down a shaft, a throw over a cliff). */
	public static final int MAX_FLIGHT_TICKS = 40;
	/** The least damage that counts as a hit. */
	public static final float MIN_HIT_DAMAGE = 1.0F;
	/** Where a wound opens when the blow's height is unknown, as a share of the body's height from its feet. */
	public static final double CHEST_HEIGHT = 0.6D;
	/** How long the thrown drop's splash and the landing's mark are shown. */
	public static final int SPLASH_CUE_TICKS = 16;
	public static final int LANDING_CUE_TICKS = 12;

	private static final float KILL_MAX_ML = 40.0F;
	private static final float HIT_BASE_ML = 2.0F;
	private static final float HIT_MAX_ML = 12.0F;
	private static final float CAST_MAX_ML = 10.0F;
	/** Damage that buys each extra drop past the first, up to three. */
	private static final float DAMAGE_PER_EXTRA_DROP = 6.0F;
	/** Damage at which a throw reaches its full speed. */
	private static final float FULL_THROW_DAMAGE = 20.0F;
	/** Half the width of the cone a drop flies in, in radians. */
	private static final float CONE_HALF_ANGLE = 25.0F * Mth.DEG_TO_RAD;
	private static final double MIN_SPEED = 0.2D;
	private static final double SPEED_PER_STRENGTH = 0.4D;
	private static final double MIN_LIFT = 0.12D;
	private static final double LIFT_PER_STRENGTH = 0.12D;

	/** Half the body's max health in mL, at most 40. */
	public static float killMl(float maxHealth) {
		return Math.min(KILL_MAX_ML, Math.max(0.0F, maxHealth) * 0.5F);
	}

	/** Two mL plus half the damage, at most 12. */
	public static float hitMl(float damage) {
		return Math.min(HIT_MAX_ML, HIT_BASE_ML + Math.max(0.0F, damage) * 0.5F);
	}

	/** A tenth of the blood a cast paid, at most 10 mL. */
	public static float castMl(double paidMl) {
		return (float) Math.min(CAST_MAX_ML, Math.max(0.0D, paidMl) * 0.1D);
	}

	/** One to three drops: a light hit throws one, a harder one may throw more. */
	public static int drops(float damage, RandomSource random) {
		int extra = Math.min(2, (int) (Math.max(0.0F, damage) / DAMAGE_PER_EXTRA_DROP));
		return extra == 0 ? 1 : 1 + random.nextInt(extra + 1);
	}

	/**
	 * A drop's starting velocity in blocks per tick: away from the attacker across the ground inside a cone, rising a
	 * little, faster for a harder hit. With no direction away (an attacker straight above) it flies a random way.
	 */
	public static Vec3 throwVelocity(Vec3 awayFromAttacker, float damage, RandomSource random) {
		Vec3 flat = new Vec3(awayFromAttacker.x, 0.0D, awayFromAttacker.z);
		double yaw = flat.lengthSqr() < 1.0E-8D ? random.nextDouble() * Mth.TWO_PI : Math.atan2(flat.z, flat.x);
		yaw += (random.nextDouble() * 2.0D - 1.0D) * CONE_HALF_ANGLE;
		double strength = Math.min(1.0D, Math.max(0.0F, damage) / FULL_THROW_DAMAGE);
		double jitter = 0.85D + random.nextDouble() * 0.3D;
		double speed = (MIN_SPEED + SPEED_PER_STRENGTH * strength) * jitter;
		double lift = (MIN_LIFT + LIFT_PER_STRENGTH * strength) * jitter;
		return new Vec3(Math.cos(yaw) * speed, lift, Math.sin(yaw) * speed);
	}
}

package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

/**
 * The Living Claws' rake finisher (weapon forms in the moveset, 2026-11-28): a rake on an Obscured body from behind
 * spends the Obscured for a guaranteed critical. Pure: the client and the tests read it as the server does.
 */
public final class LivingClawsRules {
	/** The critical's multiplier, the vanilla critical's; a rake that was already critical keeps its own if higher. */
	public static final float CRITICAL_MULTIPLIER = 1.5F;
	/**
	 * Behind: the way from the body to the raker lies within 60 degrees of the body's back (the cosine against its
	 * facing is at most this). Only the level directions count.
	 */
	public static final double BEHIND_DOT = -0.5D;
	/** How large the tear through the spent shade is, as a share of the body's height. */
	public static final double TEAR_HEIGHT_SHARE = 0.6D;
	/** The blindside's rake (the follow-up of 2026-11-28): its cuts' half-length as a share of the body's height. */
	public static final double RAKE_HEIGHT_SHARE = 0.85D;
	/** How long the rake's cuts and the shadow after them last, in ticks. */
	public static final int RAKE_TICKS = 16;
	/** The rake's roll in degrees from level: a diagonal stroke down the back (the second rake mirrors it). */
	public static final int RAKE_ROLL = 55;
	/** Tenebris's cast impact at the wound, at its largest. */
	public static final double IMPACT_RADIUS = 2.2D;
	/** The shadow the wound breathes out. */
	public static final double MIST_RADIUS = 1.1D;

	private LivingClawsRules() {
	}

	/**
	 * Whether a body facing along ({@code facingX}, {@code facingZ}) is raked from behind by an attacker that lies along
	 * ({@code toAttackerX}, {@code toAttackerZ}) from it.
	 */
	public static boolean fromBehind(double facingX, double facingZ, double toAttackerX, double toAttackerZ) {
		double facing = Math.sqrt(facingX * facingX + facingZ * facingZ);
		double toAttacker = Math.sqrt(toAttackerX * toAttackerX + toAttackerZ * toAttackerZ);
		if (facing < 1.0E-6D || toAttacker < 1.0E-6D) return false;
		return (facingX * toAttackerX + facingZ * toAttackerZ) / (facing * toAttacker) <= BEHIND_DOT;
	}

	/** {@link #fromBehind} for a body whose body yaw is {@code bodyYawDegrees} (Minecraft's: 0 faces south, +z). */
	public static boolean fromBehind(float bodyYawDegrees, double toAttackerX, double toAttackerZ) {
		double yaw = Math.toRadians(bodyYawDegrees);
		return fromBehind(-Math.sin(yaw), Math.cos(yaw), toAttackerX, toAttackerZ);
	}

	/** The rake's multiplier once the finisher makes it critical. */
	public static float criticalMultiplier(float current) {
		return Math.max(current, CRITICAL_MULTIPLIER);
	}
}

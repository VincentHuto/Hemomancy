package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;

/**
 * Crystalline Bloom as Congeatio's spender (blood moveset, stage 3), as plain numbers: every rimed body near the caster
 * takes a share of its current health by the Rime it carries, and the Rime is spent. Three levels (Set) are worth a
 * quarter of its health; a full Edacious caster's fourth and fifth levels are worth more. A body with no Rime is not a
 * target, and a bloom with no rimed body in reach is refused before payment.
 */
public final class CrystallineBloomRules {
	/** How far the bloom reaches round the caster. */
	public static final double RADIUS = 6.0D;
	/** The share of current health three levels of Rime are worth. */
	public static final float HEALTH_SHARE = 0.25F;
	/** The levels that are worth {@link #HEALTH_SHARE}: a Set body. */
	public static final int FULL_LEVELS = SchoolStateRules.BASE_CAP;
	/** Levels counted at most: the raised cap. */
	public static final int MAX_LEVELS = SchoolStateRules.RAISED_CAP;
	/** The most one bloom deals a boss, and any other body over {@link #LARGE_BODY_MAX_HEALTH} max health. */
	public static final float BOSS_DAMAGE_CAP = 12.0F, LARGE_BODY_DAMAGE_CAP = 20.0F;
	public static final float LARGE_BODY_MAX_HEALTH = 100.0F;

	private CrystallineBloomRules() {
	}

	/** Whether a body carrying {@code levels} of Rime is a target. */
	public static boolean target(int levels) {
		return levels > 0;
	}

	/**
	 * What the bloom deals a body of {@code health} carrying {@code levels} of Rime, at Crimson Mastery {@code mastery},
	 * never more than {@code cap}: a quarter of its health at three levels, by level, counted up to five.
	 */
	public static float damage(float health, double mastery, int levels, float cap) {
		if (!target(levels) || health <= 0.0F) return 0.0F;
		float spent = Math.min(levels, MAX_LEVELS) / (float) FULL_LEVELS;
		return Math.min(cap, (float) (health * HEALTH_SHARE * mastery * spent));
	}

	/** The most one bloom deals a body: a boss's cap, a large body's, or no cap. */
	public static float cap(boolean boss, float maxHealth) {
		if (boss) return BOSS_DAMAGE_CAP;
		return maxHealth > LARGE_BODY_MAX_HEALTH ? LARGE_BODY_DAMAGE_CAP : Float.MAX_VALUE;
	}
}

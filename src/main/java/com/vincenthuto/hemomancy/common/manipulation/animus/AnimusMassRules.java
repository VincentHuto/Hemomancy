package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * What Animus's mass may move (blood moveset, stage 3): the one rule the Hematic Tide's carry and Blood Binding's heave
 * both ask, so the two never disagree. A body moved by the school's mass is carried or reeled; a body it may not move
 * is hit where it stands and only thrown or tugged, so no moved player's client fights its own prediction.
 */
public final class AnimusMassRules {
	/** The tallest body the mass carries, in blocks. */
	public static final double MAX_HEIGHT = 2.5D;
	/** The heaviest body the mass carries, by its maximum health. */
	public static final double MAX_HEALTH = 100.0D;
	/** How long a body the mass brought down stays staggered, in ticks. */
	public static final int STAGGER_TICKS = 10;
	/** A boss's stagger: half as long. */
	public static final int BOSS_STAGGER_TICKS = 5;

	private AnimusMassRules() {
	}

	/** Whether the mass may move a body this tall and this heavy: never a boss and never a player. */
	public static boolean movable(double height, double maxHealth, boolean boss, boolean player) {
		return !boss && !player && height <= MAX_HEIGHT && maxHealth <= MAX_HEALTH;
	}

	/** {@link #movable(double, double, boolean, boolean)} for a body in the world. */
	public static boolean movable(LivingEntity body) {
		return body != null && movable(body.getBbHeight(), body.getMaxHealth(), HemoEntityPredicates.isBoss(body),
				body instanceof Player);
	}

	/** How long the mass holds a body it brought down: {@link #STAGGER_TICKS}, a boss {@link #BOSS_STAGGER_TICKS}. */
	public static int holdTicks(boolean boss) {
		return boss ? BOSS_STAGGER_TICKS : STAGGER_TICKS;
	}
}

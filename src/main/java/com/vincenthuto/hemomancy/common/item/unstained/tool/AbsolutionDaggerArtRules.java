package com.vincenthuto.hemomancy.common.item.unstained.tool;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Absolution Dagger's swing as a weapon-art move (stage 3, 2026-12-04; starting values for the owner to tune). One
 * light move, the old stroke: a low coil and an upward thrust under the guard, quick as the dagger's attack speed. Its
 * execution bonus lands inside the hit ({@link #executionBonus}, through {@code strikeBonus}), not as a second hurt.
 */
public final class AbsolutionDaggerArtRules {
	private static final String PREFIX = "absolution_dagger/";
	/** The most the execution adds, against a body all but dead. */
	public static final float MAX_EXECUTION_BONUS = 5.0F;

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	public static final WeaponMove THRUST = new WeaponMove(PREFIX + "thrust", 3, 2, 4, 4,
			new HitShape.Line(3.0, 0.8), 1.0F, .1F, .08, .1F, false, false);

	public static final WeaponMoveset MOVESET = new WeaponMoveset(List.of(THRUST),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

	private AbsolutionDaggerArtRules() {
	}

	/** The flat bonus against a body at {@code health} of {@code maxHealth}: the share it has lost, of the most. */
	public static float executionBonus(float health, float maxHealth) {
		if (maxHealth <= 0.0F) return 0.0F;
		return Math.max(0.0F, 1.0F - health / maxHealth) * MAX_EXECUTION_BONUS;
	}
}

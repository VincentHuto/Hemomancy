package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Living Spear's swings as weapon-art moves (weapon arts stage 2, 2026-11-30; starting values for the owner to tune).
 * Two-handed: three thrusts straight down the look, the last a step deeper, then a short sweep of the haft. Its use (hold
 * and release: the Illuminated lunge) and its sneak-use (the Temper's guard) stay its own, so the moveset has no heavy,
 * channel, guard or movement.
 */
public final class LivingSpearArtRules {
	private static final String LIGHT = "living_spear/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	public static final WeaponMove THRUST_ONE = thrust("thrust_one", 4, 5, 1.0F, .12);
	public static final WeaponMove THRUST_TWO = thrust("thrust_two", 4, 5, 1.0F, .12);
	/** The third drives a step deeper and a little harder. */
	public static final WeaponMove THRUST_THREE = new WeaponMove(LIGHT + "thrust_three", 5, 2, 6, 7,
			new HitShape.Line(4.5, 1), 1.15F, .35F, .22, 0, false, true);
	/** The haft swept round across the front to clear what the thrusts drove in. */
	public static final WeaponMove HAFT_SWEEP = new WeaponMove(LIGHT + "haft_sweep", 6, 3, 9, 0,
			new HitShape.Arc(120, 3), .9F, .6F, .05, .2F, false, true);

	public static final WeaponMoveset MOVESET = new WeaponMoveset(List.of(THRUST_ONE, THRUST_TWO, THRUST_THREE, HAFT_SWEEP),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

	private LivingSpearArtRules() {
	}

	private static WeaponMove thrust(String name, int windup, int recovery, float damage, double lunge) {
		return new WeaponMove(LIGHT + name, windup, 2, recovery, 6, new HitShape.Line(4.5, 1), damage, .25F, lunge, 0,
				false, true);
	}
}

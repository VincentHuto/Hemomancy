package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Living Torch's swings as weapon-art moves (stage 2, 2026-11-30; starting values for the owner to tune). One-handed:
 * a short lunging jab of the crown down the look, then the brand swung across the front. Its use is still the breath,
 * its sneak-use still the Temper's guard and its movement the Temper's, so the moveset defines no heavy, channel, guard
 * or movement.
 */
public final class LivingTorchArtRules {
	private static final String PREFIX = "living_torch/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	public static final WeaponMove JAB = new WeaponMove(PREFIX + "jab", 4, 2, 5, 7,
			new HitShape.Line(3.5, 1), 1.0F, .2F, .12, .2F, false, false);
	public static final WeaponMove BRAND_SWING = new WeaponMove(PREFIX + "brand_swing", 5, 3, 7, 0,
			new HitShape.Arc(100, 3), 1.15F, .4F, .05, .25F, false, false);

	public static final WeaponMoveset MOVESET = new WeaponMoveset(List.of(JAB, BRAND_SWING),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

	private LivingTorchArtRules() {
	}
}

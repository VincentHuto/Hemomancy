package com.vincenthuto.hemomancy.common.item.unstained.tool;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Unstained Warhammer's moves (weapon arts stage 3, 2026-12-04; two-handed since the owner's ruling of 2026-12-05;
 * starting values for the owner to tune). It fights as the unleashed Living Axe does: two wide swings, then the old
 * overhead slam brought down into the ground, which lands down the look and rings out round the wielder as the axe's
 * hew. No move has knockback of its own: the hammer's purity-scaled push in {@code hurtEnemy} is its knockback.
 */
public final class UnstainedWarhammerArtRules {
	private static final String PREFIX = "unstained_warhammer/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	public static final WeaponMove SWING = new WeaponMove(PREFIX + "swing", 10, 4, 12, 8,
			new HitShape.Arc(160, 3.5), .8F, 0.0F, .1, .4F, false, false);
	public static final WeaponMove REVERSE_SWING = new WeaponMove(PREFIX + "reverse_swing", 9, 4, 12, 8,
			new HitShape.Arc(160, 3.5), .8F, 0.0F, .1, .4F, false, false);
	public static final WeaponMove SLAM = new WeaponMove(PREFIX + "slam", 14, 3, 16, 0,
			new HitShape.Both(new HitShape.Line(3.5, 1.5), new HitShape.Ring(3.0)), 1.4F, 0.0F, .1, .5F, false, false);

	public static final WeaponMoveset MOVESET = new WeaponMoveset(List.of(SWING, REVERSE_SWING, SLAM),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

	private UnstainedWarhammerArtRules() {
	}
}

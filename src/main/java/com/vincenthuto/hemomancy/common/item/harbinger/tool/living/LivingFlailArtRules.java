package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Living Flail's swings as weapon-art moves (stage 2 of 2026-11-30; starting values for the owner to tune). One-handed,
 * slow and heavy: an overhand smash that stirs the head overhead and lashes it down in front (the old flail stroke), then
 * a flat whirling sweep, each knocking back what it hits. While the head is thrown ({@link LivingFlailDeployment}) the
 * handle has nothing to swing: the moveset is empty and a press does nothing. The hold-and-throw use, the Temper's guard
 * on sneak-use and the Temper's movement are untouched, so no moveset defines a heavy, a guard or a movement.
 */
public final class LivingFlailArtRules {
	private static final String ID = "living_flail/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	/** The head lands about 3.5 blocks ahead; the ring is the splash close about the wielder (rings centre on the feet). */
	public static final WeaponMove OVERHAND_SMASH = new WeaponMove(ID + "overhand_smash", 9, 3, 9, 8,
			new HitShape.Both(new HitShape.Line(3.5, 1.5), new HitShape.Ring(1.5)), 1.4F, .8F, .05, .4F, false, false);
	public static final WeaponMove WHIRLING_SWEEP = new WeaponMove(ID + "whirling_sweep", 8, 4, 10, 0,
			new HitShape.Arc(160, 3.5), 1.1F, .6F, 0, .35F, false, false);

	public static final WeaponMoveset IN_HAND = new WeaponMoveset(List.of(OVERHAND_SMASH, WHIRLING_SWEEP),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
	/** The head is out on its throw: no light move, no input claimed beyond the press it swallows. */
	public static final WeaponMoveset THROWN = new WeaponMoveset(List.of(),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

	private LivingFlailArtRules() {
	}

	public static WeaponMoveset moveset(boolean deployed) {
		return deployed ? THROWN : IN_HAND;
	}
}

package com.vincenthuto.hemomancy.common.item.unstained.tool;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HeldMove;
import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Silthmere Glaive's moves (weapon arts stage 3, 2026-12-04; two-handed since the owner's ruling of 2026-12-05;
 * starting values for the owner to tune). It fights as the People's Steeple's sword-spear does: quick pokes down the
 * look, then its own broad cut (the old cleave's 120 degree cone), then a spin all round; held use is a lunging
 * run-through. Every reach is vanilla's 3 blocks and the glaive's +1.5.
 */
public final class SilthmereGlaiveArtRules {
	private static final String PREFIX = "silthmere_glaive/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	public static final WeaponMove POKE_ONE = poke("poke_one");
	public static final WeaponMove POKE_TWO = poke("poke_two");
	public static final WeaponMove CUT = new WeaponMove(PREFIX + "cut", 7, 2, 8, 6,
			new HitShape.Arc(120, 4.5), 1.0F, .35F, 0, .25F, false, false);
	public static final WeaponMove SPIN = new WeaponMove(PREFIX + "spin", 5, 4, 8, 0,
			new HitShape.Ring(4.0), .85F, .6F, 0, .2F, false, false);
	public static final WeaponMove RUN_THROUGH = new WeaponMove(PREFIX + "run_through", 2, 12, 10, 0,
			new HitShape.Line(2.5, 1.4), 1.4F, 1.0F, .55, 0, false, false);

	public static final WeaponMoveset MOVESET = new WeaponMoveset(List.of(POKE_ONE, POKE_TWO, CUT, SPIN),
			Optional.of(new HeldMove(RUN_THROUGH, 10, 25)), Optional.empty(), Optional.empty(), Optional.empty());

	private SilthmereGlaiveArtRules() {
	}

	private static WeaponMove poke(String name) {
		return new WeaponMove(PREFIX + name, 3, 2, 4, 6, new HitShape.Line(4.5, 1), .6F, .2F, .25, 0, false, false);
	}
}

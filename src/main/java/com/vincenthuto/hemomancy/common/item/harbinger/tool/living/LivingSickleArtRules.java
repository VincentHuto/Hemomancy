package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Living Sickle's swings as weapon-art moves (stage 2, 2026-11-30; starting values for the owner to tune). One-handed;
 * the moveset follows the mode. Short Reap is three quick reaping arcs, the last a little heavier; Blood Hook is two
 * slower hooking draws that reach further. Its use (the spin or the thrown hook) and its sneak-use (the mode cycle) stay
 * its own, so neither moveset defines a heavy, a channel, a guard or a movement.
 */
public final class LivingSickleArtRules {
	private static final String REAP = "living_sickle/short_reap/";
	private static final String HOOK = "living_sickle/blood_hook/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	public static final WeaponMove REAP_CUT = new WeaponMove(REAP + "reap", 4, 2, 4, 6,
			new HitShape.Arc(120, 2.8), 1.0F, .2F, .08, .15F, false, false);
	public static final WeaponMove RETURN_REAP = new WeaponMove(REAP + "return_reap", 3, 2, 5, 6,
			new HitShape.Arc(120, 2.8), 1.0F, .2F, .08, .15F, false, false);
	public static final WeaponMove HARVEST = new WeaponMove(REAP + "harvest", 5, 2, 7, 0,
			new HitShape.Arc(120, 2.8), 1.2F, .35F, .12, .2F, false, false);

	public static final WeaponMove HOOK_DRAW = new WeaponMove(HOOK + "hook_draw", 6, 3, 6, 8,
			new HitShape.Arc(90, 3.5), 1.1F, .15F, 0, .3F, false, false);
	public static final WeaponMove HOOK_REND = new WeaponMove(HOOK + "hook_rend", 7, 3, 8, 0,
			new HitShape.Arc(90, 3.5), 1.25F, .25F, 0, .35F, false, false);

	public static final WeaponMoveset SHORT_REAP_SET = new WeaponMoveset(List.of(REAP_CUT, RETURN_REAP, HARVEST),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
	public static final WeaponMoveset BLOOD_HOOK_SET = new WeaponMoveset(List.of(HOOK_DRAW, HOOK_REND),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

	private LivingSickleArtRules() {
	}

	public static WeaponMoveset moveset(LivingSickleMode mode) {
		return mode == LivingSickleMode.BLOOD_HOOK ? BLOOD_HOOK_SET : SHORT_REAP_SET;
	}
}

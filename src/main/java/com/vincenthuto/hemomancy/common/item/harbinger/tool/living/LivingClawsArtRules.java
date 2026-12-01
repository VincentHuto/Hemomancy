package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Living Claws' rakes as weapon-art moves (stage 2, 2026-11-30; starting values for the owner to tune). The claws are
 * in both hands, so the light chain alternates them: the weapon hand rakes inward, the free hand answers, then the
 * weapon hand rakes back out and the free hand finishes a little harder. Quick and short-reached, each rake follows the
 * look; holding attack rakes on ({@code repeatsWhileHeld}). The server strikes the same way for either hand: which hand
 * rakes is only how the client draws it. Its use, sneak-use and movement stay the Temper's, so the moveset defines no
 * heavy, channel, guard or movement.
 */
public final class LivingClawsArtRules {
	private static final String RAKES = "living_baghnakh/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	public static final WeaponMove MAIN_RAKE_INWARD = new WeaponMove(RAKES + "main_rake_inward", 2, 2, 3, 6,
			new HitShape.Arc(90, 2.5), 1.0F, .15F, 0, .1F, true, false);
	public static final WeaponMove OFF_RAKE_INWARD = new WeaponMove(RAKES + "off_rake_inward", 2, 2, 3, 6,
			new HitShape.Arc(90, 2.5), 1.0F, .15F, 0, .1F, true, false);
	public static final WeaponMove MAIN_RAKE_OUTWARD = new WeaponMove(RAKES + "main_rake_outward", 2, 2, 3, 6,
			new HitShape.Arc(90, 2.5), 1.0F, .15F, 0, .1F, true, false);
	/** The last link: a beat longer to recover, a little heavier, and it throws the body back. */
	public static final WeaponMove OFF_RAKE_OUTWARD = new WeaponMove(RAKES + "off_rake_outward", 2, 2, 5, 0,
			new HitShape.Arc(90, 2.5), 1.15F, .35F, 0, .1F, true, false);

	/** The rakes the free hand strikes; the client draws them on the off arm while the weapon hand rests. */
	public static final List<WeaponMove> OFF_HAND_RAKES = List.of(OFF_RAKE_INWARD, OFF_RAKE_OUTWARD);

	public static final WeaponMoveset MOVESET = new WeaponMoveset(
			List.of(MAIN_RAKE_INWARD, OFF_RAKE_INWARD, MAIN_RAKE_OUTWARD, OFF_RAKE_OUTWARD),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

	private LivingClawsArtRules() {
	}
}

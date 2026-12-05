package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.common.item.unstained.tool.SilthmereGlaiveArtRules;

/**
 * How the Silthmere Glaive's moves look (two-handed since the owner's ruling of 2026-12-05: "somewhat similar to the
 * extended form of the People's Steeple"). It rests in the sword-spear's carry and plays the sword-spear's own pokes,
 * spin and run-through, timed from the glaive's moves; its broad cut is the unleashed Living Axe's two-handed sweep
 * across the front. The one-handed flat cut of weapon arts stage 3 (2026-12-04) went with the second hand.
 */
public final class SilthmereGlaiveMotions {
	private SilthmereGlaiveMotions() {
	}

	public static void register() {
		WeaponArtMotions.register(SilthmereGlaiveArtRules.POKE_ONE.id(), PeoplesSteepleMotions.poke(SilthmereGlaiveArtRules.POKE_ONE, 0));
		WeaponArtMotions.register(SilthmereGlaiveArtRules.POKE_TWO.id(), PeoplesSteepleMotions.poke(SilthmereGlaiveArtRules.POKE_TWO, .12F));
		WeaponArtMotions.register(SilthmereGlaiveArtRules.CUT.id(), LivingAxeMotions.sweep(SilthmereGlaiveArtRules.CUT, 1));
		WeaponArtMotions.register(SilthmereGlaiveArtRules.SPIN.id(), PeoplesSteepleMotions.spin(SilthmereGlaiveArtRules.SPIN));
		WeaponArtMotions.register(SilthmereGlaiveArtRules.RUN_THROUGH.id(),
				PeoplesSteepleMotions.runThrough(SilthmereGlaiveArtRules.RUN_THROUGH));
	}
}

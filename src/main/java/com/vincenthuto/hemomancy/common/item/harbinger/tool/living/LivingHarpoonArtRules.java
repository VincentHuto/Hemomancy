package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Living Harpoon's strokes as weapon-art moves (the Whalesong Scrimshaw's form, 2026-12-10; starting values for the
 * owner to tune). Two-handed and in the Spear's family, but its own: a quick jab off the barbs, a driving thrust, a gaff
 * hook that bites short and close, then the butt of the shaft swept round. Its use (draw and throw the chained head) and
 * its sneak-use (the Temper's guard) stay outside the moveset, so it has no heavy, channel, guard or movement, and no
 * riptide lunge.
 */
public final class LivingHarpoonArtRules {
	/** Every stroke's id starts with this, as the Spear's start with its own. */
	public static final String LIGHT = "living_harpoon/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	/** A short, fast jab off the barbs. */
	public static final WeaponMove JAB = new WeaponMove(LIGHT + "jab", 3, 2, 4, 6,
			new HitShape.Line(4.0, 0.9), .85F, .15F, .08, 0, false, true);
	/** The shaft driven down the look, a step behind it. */
	public static final WeaponMove DRIVE = new WeaponMove(LIGHT + "drive", 5, 2, 6, 7,
			new HitShape.Line(5.0, 1.0), 1.2F, .4F, .2, 0, false, true);
	/** The barbs set short and close and hauled back: it barely shoves what it bites. */
	public static final WeaponMove GAFF_HOOK = new WeaponMove(LIGHT + "gaff_hook", 4, 3, 6, 6,
			new HitShape.Line(3.2, 1.4), 1.0F, .05F, .04, .1F, true, true);
	/** The butt of the shaft swept wide across the front. */
	public static final WeaponMove BUTT_SWEEP = new WeaponMove(LIGHT + "butt_sweep", 6, 3, 9, 0,
			new HitShape.Arc(140, 3.0), .8F, .7F, .03, .2F, false, true);

	public static final WeaponMoveset MOVESET = new WeaponMoveset(List.of(JAB, DRIVE, GAFF_HOOK, BUTT_SWEEP),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

	private LivingHarpoonArtRules() {
	}
}

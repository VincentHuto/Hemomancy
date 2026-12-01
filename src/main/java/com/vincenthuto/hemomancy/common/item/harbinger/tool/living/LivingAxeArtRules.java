package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Living Axe's swings as weapon-art moves (design of 2026-11-30; starting values for the owner to tune). Tame it is
 * one-handed and chops; unleashed its haft stretches and it is two-handed, with wide sweeps and a hew into the ground
 * whose ring took over the old unleashed swing's area hit. Its use still unleashes and rests it; its sneak-use is still
 * the Temper's guard and its movement the Temper's, so neither moveset defines a guard or a movement.
 */
public final class LivingAxeArtRules {
	/** How long the haft takes to stretch out or draw in; matches the Blockbench build's UNLEASH_TICKS. */
	public static final int UNLEASH_TICKS = 10;

	private static final String TAME = "living_axe/tame/";
	private static final String UNLEASHED = "living_axe/unleashed/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	public static final WeaponMove FOREHAND_CHOP = new WeaponMove(TAME + "forehand_chop", 8, 3, 6, 7,
			new HitShape.Arc(100, 3), 1.0F, .3F, .1, .3F, false, false);
	public static final WeaponMove BACKHAND_CHOP = new WeaponMove(TAME + "backhand_chop", 6, 3, 8, 7,
			new HitShape.Arc(100, 3), 1.0F, .3F, .1, .3F, false, false);
	public static final WeaponMove OVERHEAD_HEW = new WeaponMove(TAME + "overhead_hew", 9, 3, 10, 0,
			new HitShape.Line(3.5, 1.2), 1.4F, .6F, .1, .4F, false, false);

	public static final WeaponMove WIDE_SWEEP = new WeaponMove(UNLEASHED + "wide_sweep", 8, 4, 10, 8,
			new HitShape.Arc(170, 4), 1.1F, .6F, .12, .4F, false, true);
	public static final WeaponMove REVERSE_SWEEP = new WeaponMove(UNLEASHED + "reverse_sweep", 7, 4, 10, 8,
			new HitShape.Arc(170, 4), 1.1F, .6F, .12, .4F, false, true);
	public static final WeaponMove GROUND_HEW = new WeaponMove(UNLEASHED + "ground_hew", 11, 3, 14, 0,
			new HitShape.Both(new HitShape.Line(4, 1.5), new HitShape.Ring(3)), 1.5F, 1.0F, .1, .5F, false, true);

	public static final WeaponMoveset TAME_SET = new WeaponMoveset(List.of(FOREHAND_CHOP, BACKHAND_CHOP, OVERHEAD_HEW),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
	public static final WeaponMoveset UNLEASHED_SET = new WeaponMoveset(List.of(WIDE_SWEEP, REVERSE_SWEEP, GROUND_HEW),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

	private LivingAxeArtRules() {
	}

	public static WeaponMoveset moveset(boolean unleashed) {
		return unleashed ? UNLEASHED_SET : TAME_SET;
	}
}

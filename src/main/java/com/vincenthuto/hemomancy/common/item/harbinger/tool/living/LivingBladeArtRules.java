package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import java.util.List;
import java.util.Optional;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;

/**
 * The Living Blade's cuts as weapon-art moves (stage 2, 2026-11-30; starting values for the owner to tune). One-handed in
 * either state: a forehand cut down across the body, then a rising backhand back out. Unleashed the blade is longer and
 * heavier: the same two cuts reach further, come a touch slower, land harder and leave a blood streak. Its use still
 * unleashes and rests it; its sneak-use is still the Temper's guard and its movement the Temper's, so neither moveset
 * defines a heavy, a channel, a guard or a movement.
 */
public final class LivingBladeArtRules {
	/** The tame blade's flat bonus on each body it cuts (the old tame hit's extra 5). */
	public static final float TAME_BONUS = 5.0F;
	/** The unleashed blade's extra wound, landed once per move on its first body, as the old unleashed hit's 20 was. */
	public static final float UNLEASHED_WOUND = 20.0F;
	/** The unleashed hit's blood price per point of the blade's attack, paid once per move. */
	public static final float UNLEASHED_PRICE_PER_DAMAGE = 75.0F;

	private static final String TAME = "living_blade/tame/";
	private static final String UNLEASHED = "living_blade/unleashed/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	public static final WeaponMove FOREHAND = new WeaponMove(TAME + "forehand", 4, 2, 5, 7,
			new HitShape.Arc(110, 3), 1.0F, .2F, .08, .2F, false, false);
	public static final WeaponMove BACKHAND = new WeaponMove(TAME + "backhand", 4, 2, 6, 7,
			new HitShape.Arc(110, 3), 1.0F, .2F, .08, .2F, false, false);

	public static final WeaponMove UNLEASHED_FOREHAND = new WeaponMove(UNLEASHED + "forehand", 5, 3, 6, 7,
			new HitShape.Arc(110, 3.5), 1.15F, .35F, .1, .3F, false, true);
	public static final WeaponMove UNLEASHED_BACKHAND = new WeaponMove(UNLEASHED + "backhand", 5, 3, 7, 7,
			new HitShape.Arc(110, 3.5), 1.15F, .35F, .1, .3F, false, true);

	public static final WeaponMoveset TAME_SET = new WeaponMoveset(List.of(FOREHAND, BACKHAND),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
	public static final WeaponMoveset UNLEASHED_SET = new WeaponMoveset(List.of(UNLEASHED_FOREHAND, UNLEASHED_BACKHAND),
			Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

	private LivingBladeArtRules() {
	}

	public static WeaponMoveset moveset(boolean unleashed) {
		return unleashed ? UNLEASHED_SET : TAME_SET;
	}
}

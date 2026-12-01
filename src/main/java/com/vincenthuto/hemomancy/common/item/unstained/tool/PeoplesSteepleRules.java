package com.vincenthuto.hemomancy.common.item.unstained.tool;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.item.weaponart.HeldMove;
import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import net.minecraft.sounds.SoundEvent;

/**
 * Every number of the People's Steeple (design of 2026-11-30; starting values for the owner to tune in play). The
 * greatsword is one-handed, slow and wide; the sword-spear is two-handed, quick and forward. Ticks are wind-up /
 * strike / recovery.
 */
public final class PeoplesSteepleRules {
	/** The weapon's own hit before a move's weight: Unstained tier (8) plus this, plus the base 1. */
	public static final int ATTACK_DAMAGE = 3;
	public static final float ATTACK_SPEED = -3.0F;
	/** How long the hilt takes to draw out or slide home. */
	public static final int SWITCH_TICKS = 12;

	/** Flat damage at full purity, scaled down with it. */
	public static final float PURITY_BONUS = 1.5F;

	/** Flame wreathing: the channel's hold, how long the flame lasts, and what it adds to a hit. */
	public static final int CHANNEL_TICKS = 40;
	public static final int FLAME_TICKS = 600;
	public static final float FLAME_BONUS = 2.0F;
	/** Against blood-active players and infected or fungal creatures the flame adds this many times as much. */
	public static final float PURIFYING_MULTIPLIER = 2.0F;
	public static final double IGNITE_RADIUS = 2.5;
	public static final int GROUND_FLAME_TICKS = 60;

	private static final String GREATSWORD = "peoples_steeple/greatsword/";
	private static final String SPEAR = "peoples_steeple/spear/";

	// id, windup, strike, recovery, chain window, shape, damage, knockback, lunge, slow, follows look, trail
	public static final WeaponMove DOWN_CUT = new WeaponMove(GREATSWORD + "down_cut", 8, 3, 10, 8,
			new HitShape.Arc(150, 3.5), 1.0F, .4F, .15, .5F, false, true);
	public static final WeaponMove RISING_BACKHAND = new WeaponMove(GREATSWORD + "rising_backhand", 7, 3, 10, 8,
			new HitShape.Arc(140, 3.5), 1.0F, .4F, .15, .5F, false, true);
	public static final WeaponMove OVERHEAD_SLAM = new WeaponMove(GREATSWORD + "overhead_slam", 12, 3, 14, 0,
			new HitShape.Both(new HitShape.Line(4, 1.5), new HitShape.Ring(1.5)), 1.5F, .9F, .1, .6F, false, true);
	public static final WeaponMove CHARGED_CLEAVE = new WeaponMove(GREATSWORD + "charged_cleave", 4, 4, 16, 0,
			new HitShape.Both(new HitShape.Line(4.5, 1.5), new HitShape.Ring(3)), 2.0F, 1.2F, .45, 0, false, true);
	public static final WeaponMove GREATSWORD_IGNITE = new WeaponMove(GREATSWORD + "ignite", 2, 2, 8, 0,
			new HitShape.Ring(IGNITE_RADIUS), .4F, .5F, 0, 0, false, false);

	public static final WeaponMove POKE_ONE = poke("poke_one");
	public static final WeaponMove POKE_TWO = poke("poke_two");
	public static final WeaponMove POKE_THREE = poke("poke_three");
	public static final WeaponMove SPINNING_SWEEP = new WeaponMove(SPEAR + "spinning_sweep", 5, 4, 8, 0,
			new HitShape.Ring(3.5), .8F, .6F, 0, .2F, false, true);
	public static final WeaponMove RUN_THROUGH = new WeaponMove(SPEAR + "run_through", 2, 12, 10, 0,
			new HitShape.Line(2.5, 1.4), 1.4F, 1.0F, .55, 0, false, true);
	public static final WeaponMove SPEAR_IGNITE = new WeaponMove(SPEAR + "ignite", 2, 2, 8, 0,
			new HitShape.Ring(IGNITE_RADIUS), .4F, .5F, 0, 0, false, false);

	public static final WeaponMoveset GREATSWORD_SET = new WeaponMoveset(
			List.of(DOWN_CUT, RISING_BACKHAND, OVERHEAD_SLAM),
			Optional.of(new HeldMove(CHARGED_CLEAVE, 15, 30)),
			Optional.of(new HeldMove(GREATSWORD_IGNITE, CHANNEL_TICKS, CHANNEL_TICKS)),
			Optional.empty(), Optional.empty());
	public static final WeaponMoveset SPEAR_SET = new WeaponMoveset(
			List.of(POKE_ONE, POKE_TWO, POKE_THREE, SPINNING_SWEEP),
			Optional.of(new HeldMove(RUN_THROUGH, 10, 25)),
			Optional.of(new HeldMove(SPEAR_IGNITE, CHANNEL_TICKS, CHANNEL_TICKS)),
			Optional.empty(), Optional.empty());

	private PeoplesSteepleRules() {
	}

	private static WeaponMove poke(String name) {
		return new WeaponMove(SPEAR + name, 3, 2, 4, 6, new HitShape.Line(5, 1), .55F, .2F, .25, 0, false, true);
	}

	/** The moves that leave lingering flame on the ground while the blade burns. */
	public static boolean leavesGroundFlame(WeaponMove move) {
		return move == OVERHEAD_SLAM || move == CHARGED_CLEAVE || move == RUN_THROUGH;
	}

	/** The sound a move makes as it strikes: the greatsword's deep swing, the sword-spear's thrust, the ignition's burst. */
	public static Supplier<SoundEvent> strikeSound(WeaponMove move) {
		if (move == GREATSWORD_IGNITE || move == SPEAR_IGNITE) return SoundInit.PEOPLES_STEEPLE_BURST;
		if (move.id().startsWith(SPEAR)) return SoundInit.PEOPLES_STEEPLE_POKE;
		return SoundInit.PEOPLES_STEEPLE_SWING_HEAVY;
	}

	public static WeaponMoveset moveset(SteepleForm form) {
		return form == SteepleForm.SPEAR ? SPEAR_SET : GREATSWORD_SET;
	}
}

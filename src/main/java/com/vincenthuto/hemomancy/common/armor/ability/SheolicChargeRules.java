package com.vincenthuto.hemomancy.common.armor.ability;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * The numbers of the Sheolic set's charges (SS-11, SS-12). A charge is one level of a school state on an enemy; spent,
 * it adds time to its school's bonus on the wearer. More charges make a ward last longer, never work harder.
 */
public final class SheolicChargeRules {
	/** What one charge adds to its school's bonus. */
	public static final int TICKS_PER_CHARGE = 80;
	/** No bonus runs longer than this, however many charges feed it. */
	public static final int CEILING_TICKS = 400;
	/** Bastion Stance takes the charges of every enemy this near. */
	public static final double HARVEST_RADIUS = 8.0D;
	/** An enemy the wearer kills gives up its charges from this far. */
	public static final double DEATH_RADIUS = 16.0D;
	/** A bonus that cannot be extended (none to give, or one that never runs out) is spent last. */
	public static final int NEVER = Integer.MAX_VALUE;

	/**
	 * Which school goes first when two bonuses have the same time left. Mortem is last: spending Necrosis gives up
	 * its banked debt.
	 */
	public static final List<EnumBloodTemper> ORDER = List.of(EnumBloodTemper.DUCTILIS, EnumBloodTemper.TENEBRIS,
			EnumBloodTemper.LUX, EnumBloodTemper.FERRIC, EnumBloodTemper.FLAMMEUS, EnumBloodTemper.CONGEATIO,
			EnumBloodTemper.ANIMUS, EnumBloodTemper.MORTEM);

	private SheolicChargeRules() {
	}

	/** How long a bonus with {@code remaining} ticks left runs after {@code charges} more. */
	public static int extended(int remaining, int charges) {
		long ticks = (long) Math.max(0, remaining) + (long) TICKS_PER_CHARGE * Math.max(0, charges);
		return (int) Math.min(CEILING_TICKS, ticks);
	}

	/**
	 * The school whose charge is spent when only one is: the one whose bonus has the least time left on the wearer,
	 * ties in {@link #ORDER}. Null when the enemy holds none.
	 */
	@Nullable
	public static EnumBloodTemper first(Map<EnumBloodTemper, Integer> charges, ToIntFunction<EnumBloodTemper> remaining) {
		EnumBloodTemper best = null;
		int least = 0;
		for (EnumBloodTemper school : ORDER) {
			if (charges.getOrDefault(school, 0) <= 0) continue;
			int left = remaining.applyAsInt(school);
			if (best == null || left < least) {
				best = school;
				least = left;
			}
		}
		return best;
	}

	/** Every charge an enemy holds. */
	public static int total(Map<EnumBloodTemper, Integer> charges) {
		int sum = 0;
		for (int count : charges.values()) sum += Math.max(0, count);
		return sum;
	}
}

package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * How far a Harbinger leans toward a Temper, the step of sympathy that lean reaches, and the waking engine's numbers
 * (ground blood). A Harbinger's own blood carries every Temper they lean into at {@link Step#SLIGHT} or above; stage 2
 * wakes a pool by the spiller's step for its Temper, read at the roll, and a turned pool touches the bodies standing in
 * it. Pure.
 */
public final class SympathyRules {
	private SympathyRules() {
	}

	/** The lean at which each step begins. */
	public static final double SLIGHT = 0.25D;
	public static final double MIDDLE = 0.45D;
	public static final double MAJOR = 0.70D;
	/** Total alignment at which a Harbinger's Temperament is fully grown. */
	public static final double FULL_MATURITY = 100.0D;

	/** How often each Harbinger's pools roll, in ticks (twice a second). */
	public static final int ROLL_TICKS = 10;
	/** How far from their spiller pools still roll, in blocks. */
	public static final double RANGE = 16.0D;
	/** How far from a pool an enemy may stand for a reaction to reach it, in blocks. */
	public static final double REACH = 4.0D;
	/** The most bodies one reaction reaches. */
	public static final int MAX_TARGETS = 4;
	/**
	 * How far a travelling woken effect (an orb, a heart) may be from its body before it is let go, in blocks: three
	 * times {@link #REACH}, so a body that runs from it is not chased across the field.
	 */
	public static final double LEASH = 12.0D;
	/** Each step's chance a roll. */
	public static final float SLIGHT_CHANCE = 0.08F;
	public static final float MIDDLE_CHANCE = 0.12F;
	public static final float MAJOR_CHANCE = 0.06F;
	/** The longest a turned pool stays turned; it is gone when its turn ends. */
	public static final int TURNED_TICKS = 200;
	/** How long two bodies that traded damage stay in one another's fight. */
	public static final int FIGHT_TICKS = 200;
	/** The least time between two recoils of one pool. */
	public static final int RECOIL_GAP_TICKS = 100;
	/** How long the recoil's look lasts. */
	public static final int RECOIL_LOOK_TICKS = 20;
	/** What a turned pool spends each time it lays its state on a body, in mL. */
	public static final float TURNED_TOUCH_ML = 2.0F;
	/** How far out from its surface a turned pool reaches a body standing in it, in blocks. */
	public static final double TOUCH_OUT = 1.5D;
	/** How far behind its surface a body may sink (a foot in a carpet or a slab's top) and still stand in a pool. */
	public static final double TOUCH_BEHIND = 0.1D;
	/** What a middle reaction spends a strike, in mL. */
	public static final float MIDDLE_ML = 8.0F;
	/** How near its spiller must come for a pool of the opposite Temper to recoil, in blocks. */
	public static final double RECOIL_REACH = 3.0D;
	/** The major reaction reaches two bodies from this many mL and four from {@link #MAJOR_FOUR_ML}. */
	public static final float MAJOR_TWO_ML = 16.0F;
	public static final float MAJOR_FOUR_ML = 64.0F;
	/** The major reaction's damage: {@link #MAJOR_LEAST_DAMAGE} at nothing, rising straight to the most at 64 mL. */
	public static final float MAJOR_LEAST_DAMAGE = 6.0F;
	public static final float MAJOR_MOST_DAMAGE = 12.0F;

	public enum Step {
		NONE, SLIGHT, MIDDLE, MAJOR
	}

	/** A Temper's share of the Temperament (0 to 1) times maturity (total alignment over 100, at most 1). */
	public static double lean(double shareOfTemperament01, double totalAlignment) {
		return shareOfTemperament01 * Math.min(1.0D, Math.max(0.0D, totalAlignment) / FULL_MATURITY);
	}

	public static Step step(double lean) {
		if (lean >= MAJOR) return Step.MAJOR;
		if (lean >= MIDDLE) return Step.MIDDLE;
		if (lean >= SLIGHT) return Step.SLIGHT;
		return Step.NONE;
	}

	/** The step a pool of {@code age} reacts at: wet blood as the lean says, tacky one lower, dry and gone never. */
	public static Step lowered(Step step, BloodPoolRules.Age age) {
		return switch (age) {
			case WET -> step;
			case TACKY -> step == Step.NONE ? Step.NONE : Step.values()[step.ordinal() - 1];
			case DRY, GONE -> Step.NONE;
		};
	}

	/** The chance a roll at {@code step} wakes the pool. */
	public static float chance(Step step) {
		return switch (step) {
			case NONE -> 0.0F;
			case SLIGHT -> SLIGHT_CHANCE;
			case MIDDLE -> MIDDLE_CHANCE;
			case MAJOR -> MAJOR_CHANCE;
		};
	}

	/** How many bodies a major reaction of {@code ml} reaches: one, two from 16 mL, four from 64. */
	public static int majorTargets(float ml) {
		if (ml >= MAJOR_FOUR_ML) return 4;
		if (ml >= MAJOR_TWO_ML) return 2;
		return 1;
	}

	/** A major reaction's damage for a pool of {@code ml}: 6 at nothing, 12 from 64 mL, straight between. */
	public static float majorDamage(float ml) {
		float full = Math.min(1.0F, Math.max(0.0F, ml) / MAJOR_FOUR_ML);
		return MAJOR_LEAST_DAMAGE + (MAJOR_MOST_DAMAGE - MAJOR_LEAST_DAMAGE) * full;
	}

	/**
	 * Whether a body whose box is {@code body} stands in {@code pool}, drawn at {@code drawnRadius}: its box reaches within
	 * {@link #TOUCH_OUT} out from the pool's surface (and no more than {@link #TOUCH_BEHIND} behind it), and its outline,
	 * seen along the surface's facing, comes within the drawn disc.
	 */
	public static boolean touches(BloodPool pool, AABB body, double drawnRadius) {
		if (!(drawnRadius > 0.0D)) return false;
		Direction facing = pool.facing();
		Direction.Axis axis = facing.getAxis();
		Vec3 anchor = pool.anchor();
		double plane = axis.choose(anchor.x, anchor.y, anchor.z);
		boolean positive = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE;
		double near = positive ? body.min(axis) - plane : plane - body.max(axis);
		double far = positive ? body.max(axis) - plane : plane - body.min(axis);
		if (far < -TOUCH_BEHIND || near > TOUCH_OUT) return false;
		double distanceSqr = 0.0D;
		for (Direction.Axis across : Direction.Axis.values()) {
			if (across == axis) continue;
			double centre = across.choose(anchor.x, anchor.y, anchor.z);
			double nearest = Math.max(body.min(across), Math.min(body.max(across), centre));
			distanceSqr += (nearest - centre) * (nearest - centre);
		}
		return distanceSqr <= drawnRadius * drawnRadius;
	}

	/**
	 * Which of a pool's Tempers reacts: the one the spiller leans toward most, the first of a tie. Empty for blood with no
	 * Temper, which never wakes.
	 */
	public static <T> Optional<T> reacting(Collection<T> poolTempers, ToDoubleFunction<T> lean) {
		T best = null;
		double highest = Double.NEGATIVE_INFINITY;
		for (T temper : poolTempers) {
			double value = lean.applyAsDouble(temper);
			if (value > highest) {
				highest = value;
				best = temper;
			}
		}
		return Optional.ofNullable(best);
	}

	/** Whether a pool recoils from its spiller: it holds only the opposite of their strongest Temper. */
	public static <T> boolean recoils(Collection<T> poolTempers, @Nullable T oppositeOfStrongest) {
		if (oppositeOfStrongest == null || poolTempers.isEmpty()) return false;
		for (T temper : poolTempers) {
			if (!Objects.equals(temper, oppositeOfStrongest)) return false;
		}
		return true;
	}
}

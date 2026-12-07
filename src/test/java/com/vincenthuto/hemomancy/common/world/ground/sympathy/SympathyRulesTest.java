package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ground blood: a Harbinger's lean toward a Temper is its share of their Temperament times their maturity, and the lean
 * falls into four steps (none, slight from 0.25, middle from 0.45, major from 0.70). Stage 2: the step an aged pool
 * reacts at, the chance of each step's roll, the major reaction's size, the reacting Temper and the recoil.
 */
class SympathyRulesTest {
	@Test
	void theLeanIsTheShareTimesMaturity() {
		assertEquals(0.5D, SympathyRules.lean(1.0D, 50.0D), 1.0E-9D, "half grown, wholly leaning");
		assertEquals(0.5D, SympathyRules.lean(0.5D, 200.0D), 1.0E-9D, "maturity is capped at one");
		assertEquals(0.0D, SympathyRules.lean(1.0D, 0.0D), 1.0E-9D, "a fresh initiate has no lean");
		assertEquals(0.125D, SympathyRules.lean(0.125D, 100.0D), 1.0E-9D, "a balanced veteran has an eighth");
	}

	@Test
	void theLeanFallsIntoFourSteps() {
		assertEquals(SympathyRules.Step.NONE, SympathyRules.step(0.24D));
		assertEquals(SympathyRules.Step.SLIGHT, SympathyRules.step(0.25D));
		assertEquals(SympathyRules.Step.MIDDLE, SympathyRules.step(0.45D));
		assertEquals(SympathyRules.Step.MAJOR, SympathyRules.step(0.70D));
		assertEquals(SympathyRules.Step.MAJOR, SympathyRules.step(1.0D));
		assertEquals(SympathyRules.Step.NONE, SympathyRules.step(0.0D));
	}

	@Test
	void theEngineKeepsTheApprovedNumbers() {
		assertEquals(10, SympathyRules.ROLL_TICKS);
		assertEquals(16.0D, SympathyRules.RANGE);
		assertEquals(4.0D, SympathyRules.REACH);
		assertEquals(4, SympathyRules.MAX_TARGETS);
		assertEquals(200, SympathyRules.TURNED_TICKS);
		assertEquals(200, SympathyRules.FIGHT_TICKS);
		assertEquals(100, SympathyRules.RECOIL_GAP_TICKS);
		assertEquals(2.0F, SympathyRules.TURNED_TOUCH_ML);
		assertEquals(8.0F, SympathyRules.MIDDLE_ML);
		assertEquals(3.0D, SympathyRules.RECOIL_REACH);
	}

	@Test
	void onlyWetBloodWakesFully() {
		assertEquals(SympathyRules.Step.MAJOR, SympathyRules.lowered(SympathyRules.Step.MAJOR, BloodPoolRules.Age.WET));
		assertEquals(SympathyRules.Step.MIDDLE, SympathyRules.lowered(SympathyRules.Step.MAJOR, BloodPoolRules.Age.TACKY));
		assertEquals(SympathyRules.Step.SLIGHT, SympathyRules.lowered(SympathyRules.Step.MIDDLE, BloodPoolRules.Age.TACKY));
		assertEquals(SympathyRules.Step.NONE, SympathyRules.lowered(SympathyRules.Step.SLIGHT, BloodPoolRules.Age.TACKY));
		assertEquals(SympathyRules.Step.NONE, SympathyRules.lowered(SympathyRules.Step.NONE, BloodPoolRules.Age.TACKY));
		assertEquals(SympathyRules.Step.NONE, SympathyRules.lowered(SympathyRules.Step.MAJOR, BloodPoolRules.Age.DRY));
		assertEquals(SympathyRules.Step.NONE, SympathyRules.lowered(SympathyRules.Step.MAJOR, BloodPoolRules.Age.GONE));
	}

	@Test
	void eachStepRollsItsOwnChance() {
		assertEquals(0.0F, SympathyRules.chance(SympathyRules.Step.NONE));
		assertEquals(0.08F, SympathyRules.chance(SympathyRules.Step.SLIGHT));
		assertEquals(0.12F, SympathyRules.chance(SympathyRules.Step.MIDDLE));
		assertEquals(0.06F, SympathyRules.chance(SympathyRules.Step.MAJOR));
	}

	@Test
	void theMajorReactionGrowsWithThePool() {
		assertEquals(1, SympathyRules.majorTargets(0.0F));
		assertEquals(1, SympathyRules.majorTargets(15.9F));
		assertEquals(2, SympathyRules.majorTargets(16.0F));
		assertEquals(2, SympathyRules.majorTargets(63.9F));
		assertEquals(4, SympathyRules.majorTargets(64.0F));
		assertEquals(4, SympathyRules.majorTargets(400.0F));
		assertEquals(6.0F, SympathyRules.majorDamage(0.0F), 1.0E-6F);
		assertEquals(9.0F, SympathyRules.majorDamage(32.0F), 1.0E-6F);
		assertEquals(12.0F, SympathyRules.majorDamage(64.0F), 1.0E-6F);
		assertEquals(12.0F, SympathyRules.majorDamage(200.0F), 1.0E-6F);
	}

	@Test
	void theTemperTheSpillerLeansTowardMostReacts() {
		Map<String, Double> leans = Map.of("a", 0.3D, "b", 0.6D, "c", 0.1D);
		assertEquals(Optional.of("b"), SympathyRules.reacting(List.of("a", "b", "c"), leans::get));
		assertEquals(Optional.of("a"), SympathyRules.reacting(List.of("a", "c"), leans::get));
		assertEquals(Optional.of("c"), SympathyRules.reacting(List.of("c"), leans::get), "a lone Temper reacts even unleaned");
		assertEquals(Optional.empty(), SympathyRules.reacting(List.<String>of(), leans::get), "blood with no Temper never wakes");
		assertEquals(Optional.of("a"), SympathyRules.reacting(List.of("a", "d"), name -> 0.5D), "a tie goes to the first");
	}

	@Test
	void bloodOfTheOppositeTemperAloneRecoils() {
		assertTrue(SympathyRules.recoils(List.of("cold"), "cold"));
		assertTrue(SympathyRules.recoils(List.of("cold", "cold"), "cold"));
		assertFalse(SympathyRules.recoils(List.of("cold", "heat"), "cold"), "a pool holding more than the opposite does not");
		assertFalse(SympathyRules.recoils(List.<String>of(), "cold"), "blood with no Temper does not");
		assertFalse(SympathyRules.recoils(List.of("cold"), null), "a spiller with no strongest Temper meets no recoil");
	}

	@Test
	void aBodyStandsInATurnedPoolWithinItsDiscAndAStepAndAHalfOut() {
		BloodPool floor = pool(new Vec3(0.5D, 1.0D, 0.5D), Direction.UP);
		AABB standing = new AABB(0.2D, 1.0D, 0.2D, 0.8D, 2.95D, 0.8D);
		assertTrue(SympathyRules.touches(floor, standing, 0.5D), "a zombie on the pool");
		assertTrue(SympathyRules.touches(floor, standing.move(0.6D, 0.0D, 0.0D), 0.5D), "a box whose edge is inside the disc");
		assertFalse(SympathyRules.touches(floor, standing.move(1.2D, 0.0D, 0.0D), 0.5D), "a box beside the disc");
		assertTrue(SympathyRules.touches(floor, standing.move(0.0D, 1.5D, 0.0D), 0.5D), "feet a step and a half up");
		assertFalse(SympathyRules.touches(floor, standing.move(0.0D, 1.6D, 0.0D), 0.5D), "feet higher than that");
		assertFalse(SympathyRules.touches(floor, standing.move(0.0D, -2.5D, 0.0D), 0.5D), "a body under the floor");
		assertFalse(SympathyRules.touches(floor, standing, 0.0D), "a pool drawn at nothing");

		BloodPool ceiling = pool(new Vec3(0.5D, 4.0D, 0.5D), Direction.DOWN);
		assertTrue(SympathyRules.touches(ceiling, standing, 0.5D), "a head within a step and a half of the ceiling");
		assertFalse(SympathyRules.touches(ceiling, standing.move(0.0D, -0.6D, 0.0D), 0.5D), "a head farther down");

		BloodPool wall = pool(new Vec3(0.5D, 2.0D, 1.0D), Direction.SOUTH);
		assertTrue(SympathyRules.touches(wall, standing.move(0.0D, 0.0D, 1.0D), 0.5D), "a body standing against the wall");
		assertFalse(SympathyRules.touches(wall, standing.move(0.0D, 0.0D, 2.8D), 0.5D), "a body two steps off the wall");
		assertFalse(SympathyRules.touches(wall, standing.move(0.0D, 0.0D, -1.0D), 0.5D), "a body behind the wall");
	}

	/** Stage 3: what {@code BloodPools.turnedCovers} asks, a block cell's box or a point standing in a pool. */
	@Test
	void aCellOrAPointStandsInAPoolAsABodyDoes() {
		BloodPool floor = pool(new Vec3(0.5D, 1.0D, 0.5D), Direction.UP);
		AABB feet = new AABB(new BlockPos(0, 1, 0));
		assertTrue(SympathyRules.touches(floor, feet, 0.5D), "the cell over the pool");
		assertTrue(SympathyRules.touches(floor, feet.move(1.0D, 0.0D, 0.0D), 0.5D), "the next cell, whose edge the disc reaches");
		assertFalse(SympathyRules.touches(floor, feet.move(2.0D, 0.0D, 0.0D), 0.5D), "a cell beyond the disc");
		assertTrue(SympathyRules.touches(floor, feet.move(0.0D, 1.0D, 0.0D), 0.5D), "the cell above, within a step and a half");
		assertFalse(SympathyRules.touches(floor, feet.move(0.0D, 2.0D, 0.0D), 0.5D), "two cells up");
		assertFalse(SympathyRules.touches(floor, feet.move(0.0D, -2.0D, 0.0D), 0.5D), "a cell under the floor block");

		Vec3 over = new Vec3(0.5D, 1.5D, 0.5D);
		assertTrue(SympathyRules.touches(floor, new AABB(over, over), 0.5D), "a point half a block over the pool");
		Vec3 aside = new Vec3(1.2D, 1.5D, 0.5D);
		assertFalse(SympathyRules.touches(floor, new AABB(aside, aside), 0.5D), "a point beside the disc");
		Vec3 high = new Vec3(0.5D, 2.6D, 0.5D);
		assertFalse(SympathyRules.touches(floor, new AABB(high, high), 0.5D), "a point past a step and a half up");
	}

	private static BloodPool pool(Vec3 anchor, Direction facing) {
		return new BloodPool(1L, anchor, facing, 20.0F, 0L, 0, ResourceLocation.withDefaultNamespace("pig"), null, 0, 1, 100L);
	}
}

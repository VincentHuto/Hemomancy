package com.vincenthuto.hemomancy.common.world.ground.pool;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ground blood stage 1: a pool's numbers. Its size follows the square root of its blood, it ages from the level clock
 * (wet, tacky, dry, gone) and shrinks as it does, rain ages it faster, and a drop joins it only from the same spiller,
 * on the same plane, inside it or within half a block of its edge.
 */
class BloodPoolRulesTest {
	private static final UUID SPILLER = UUID.fromString("00000000-0000-0000-0000-000000000001");
	private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");

	private static BloodPool floorPool(float ml, long wettedAt, UUID spiller) {
		return new BloodPool(1L, new Vec3(0.5D, 64.0D, 0.5D), Direction.UP, ml, wettedAt, 0,
				Hemomancy.rloc("test"), spiller, 7, 0, 0L);
	}

	@Test
	void theRadiusFollowsTheSquareRootOfTheBlood() {
		assertEquals(0.25D, BloodPoolRules.radius(4.0F), 1.0E-9D, "4 mL is a quarter block");
		assertEquals(1.0D, BloodPoolRules.radius(64.0F), 1.0E-9D, "64 mL is one block");
		assertEquals(2.5D, BloodPoolRules.radius(400.0F), 1.0E-9D, "the 400 mL ceiling is two and a half");
		assertEquals(0.0D, BloodPoolRules.radius(0.0F), 1.0E-9D);
	}

	@Test
	void aPoolAgesFromTheClock() {
		assertEquals(BloodPoolRules.Age.WET, BloodPoolRules.age(1_000L, 1_000L));
		assertEquals(BloodPoolRules.Age.WET, BloodPoolRules.age(0L, 2_399L));
		assertEquals(BloodPoolRules.Age.TACKY, BloodPoolRules.age(0L, 2_400L));
		assertEquals(BloodPoolRules.Age.DRY, BloodPoolRules.age(0L, 4_800L));
		assertEquals(BloodPoolRules.Age.DRY, BloodPoolRules.age(0L, 9_599L));
		assertEquals(BloodPoolRules.Age.GONE, BloodPoolRules.age(0L, 9_600L));
		assertEquals(BloodPoolRules.Age.WET, BloodPoolRules.age(500L, 100L), "a clock that ran back reads wet, not gone");
	}

	@Test
	void theDrawnRadiusShrinksWithAge() {
		assertEquals(1.0D, BloodPoolRules.drawnRadius(64.0F, BloodPoolRules.Age.WET), 1.0E-9D);
		assertEquals(0.75D, BloodPoolRules.drawnRadius(64.0F, BloodPoolRules.Age.TACKY), 1.0E-9D);
		assertEquals(0.5D, BloodPoolRules.drawnRadius(64.0F, BloodPoolRules.Age.DRY), 1.0E-9D);
		assertEquals(0.0D, BloodPoolRules.drawnRadius(64.0F, BloodPoolRules.Age.GONE), 1.0E-9D);
	}

	@Test
	void absorptionGetsHalfOfWetBloodBackAndNothingOlder() {
		assertEquals(2.0D, BloodPoolRules.reabsorbed(4.0F, BloodPoolRules.Age.WET), 1.0E-9D, "a wet draw of 4 mL returns 2");
		assertEquals(0.5D, BloodPoolRules.reabsorbed(1.0F, BloodPoolRules.Age.WET), 1.0E-9D, "half of what was drawn, however little");
		assertEquals(0.0D, BloodPoolRules.reabsorbed(4.0F, BloodPoolRules.Age.TACKY), 1.0E-9D, "tacky blood gives nothing back");
		assertEquals(0.0D, BloodPoolRules.reabsorbed(4.0F, BloodPoolRules.Age.DRY), 1.0E-9D, "a dry crust gives nothing back");
	}

	@Test
	void rainAgesAnExposedPoolFourTimesFaster() {
		assertEquals(4, BloodPoolRules.RAIN_SPEED);
		assertEquals(700L, BloodPoolRules.rained(1_000L, 100), "each tick in rain moves the clock back three more");
		long wetted = BloodPoolRules.rained(0L, 600);
		assertEquals(BloodPoolRules.Age.TACKY, BloodPoolRules.age(wetted, 600L), "600 ticks of rain are 2,400 of ageing");
	}

	@Test
	void aDropJoinsOnlyNearTheEdgeOfItsOwnSpillersPoolOnTheSamePlane() {
		BloodPool pool = floorPool(64.0F, 0L, SPILLER);
		Vec3 inside = new Vec3(0.9D, 64.0D, 0.5D);
		Vec3 nearEdge = new Vec3(0.5D + 1.0D + 0.4D, 64.0D, 0.5D);
		Vec3 farEdge = new Vec3(0.5D + 1.0D + 0.6D, 64.0D, 0.5D);
		assertTrue(BloodPoolRules.joins(pool, inside, Direction.UP, SPILLER, 10L));
		assertTrue(BloodPoolRules.joins(pool, nearEdge, Direction.UP, SPILLER, 10L), "0.4 outside the edge joins");
		assertFalse(BloodPoolRules.joins(pool, farEdge, Direction.UP, SPILLER, 10L), "0.6 outside the edge does not");
		assertFalse(BloodPoolRules.joins(pool, inside, Direction.UP, OTHER, 10L), "another spiller's drop never joins");
		assertFalse(BloodPoolRules.joins(pool, inside, Direction.UP, null, 10L), "a drop with no spiller never joins");
		assertFalse(BloodPoolRules.joins(pool, inside, Direction.NORTH, SPILLER, 10L), "a wall drop never joins a floor pool");
		assertFalse(BloodPoolRules.joins(pool, new Vec3(0.9D, 65.0D, 0.5D), Direction.UP, SPILLER, 10L),
				"a floor one block up is another plane");
		assertFalse(BloodPoolRules.joins(floorPool(64.0F, 0L, null), inside, Direction.UP, SPILLER, 10L),
				"a pool that lost its spiller takes no one's blood");
		assertFalse(BloodPoolRules.joins(pool, inside, Direction.UP, SPILLER, 9_600L), "a gone pool takes nothing");
	}

	@Test
	void aPoolCoversWhatLiesInsideItsDrawnRadius() {
		BloodPool pool = floorPool(64.0F, 0L, SPILLER);
		assertTrue(BloodPoolRules.covers(pool, new Vec3(1.4D, 64.0D, 0.5D), 10L));
		assertFalse(BloodPoolRules.covers(pool, new Vec3(1.4D, 64.0D, 0.5D), 5_000L), "a dry pool has drawn in");
		assertFalse(BloodPoolRules.covers(pool, new Vec3(1.6D, 64.0D, 0.5D), 10L));
		assertFalse(BloodPoolRules.covers(pool, new Vec3(0.5D, 64.5D, 0.5D), 10L), "above the plane is not on it");
	}

	@Test
	void theLimitsAreThePlansNumbers() {
		assertEquals(400.0F, BloodPoolRules.MAX_ML);
		assertEquals(0.5D, BloodPoolRules.MERGE_REACH);
		assertEquals(48, BloodPoolRules.OWNER_CEILING);
		assertEquals(100, BloodPoolRules.SWEEP_TICKS);
	}
}

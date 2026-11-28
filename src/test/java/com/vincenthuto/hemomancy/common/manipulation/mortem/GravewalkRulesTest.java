package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules.Cell;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules.Phase;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules.Stop;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Mortem): Gravewalk's numbers and the passage's steps. */
class GravewalkRulesTest {
	/** A made-up ground: solid at y 0 everywhere unless set, open above. */
	private static final class Grid implements GravewalkRules.Ground {
		private final Map<String, Cell> cells = new HashMap<>();

		Grid set(int x, int y, int z, Cell cell) {
			cells.put(x + "," + y + "," + z, cell);
			return this;
		}

		@Override
		public Cell at(int x, int y, int z) {
			Cell cell = cells.get(x + "," + y + "," + z);
			if (cell != null) return cell;
			return y <= 0 ? Cell.SOLID : Cell.OPEN;
		}
	}

	@Test
	void thePassageStepsUpOneAndDownTwo() {
		Grid ground = new Grid();
		assertEquals(0, GravewalkRules.next(ground, 0, 1, 0, 1, 0).rise(), "level ground is level");
		ground.set(1, 1, 0, Cell.SOLID);
		assertEquals(1, GravewalkRules.next(ground, 0, 1, 0, 1, 0).rise(), "a one-block step is climbed");
		Grid down = new Grid().set(1, 0, 0, Cell.OPEN).set(1, -1, 0, Cell.OPEN);
		assertEquals(-2, GravewalkRules.next(down, 0, 1, 0, 1, 0).rise(), "a two-block drop is stepped down");
	}

	@Test
	void itStopsAtAWallFluidAndADropOverTwo() {
		Grid wall = new Grid().set(1, 1, 0, Cell.SOLID).set(1, 2, 0, Cell.SOLID);
		assertEquals(Stop.WALL, GravewalkRules.next(wall, 0, 1, 0, 1, 0).stop());
		Grid water = new Grid().set(1, 1, 0, Cell.FLUID);
		assertEquals(Stop.FLUID, GravewalkRules.next(water, 0, 1, 0, 1, 0).stop());
		Grid pond = new Grid().set(1, 0, 0, Cell.FLUID);
		assertEquals(Stop.FLUID, GravewalkRules.next(pond, 0, 1, 0, 1, 0).stop(), "water underfoot stops it");
		Grid cliff = new Grid().set(1, 0, 0, Cell.OPEN).set(1, -1, 0, Cell.OPEN).set(1, -2, 0, Cell.OPEN);
		assertEquals(Stop.DROP, GravewalkRules.next(cliff, 0, 1, 0, 1, 0).stop());
		Grid leaves = new Grid().set(1, 0, 0, Cell.SOFT);
		assertEquals(Stop.SOFT, GravewalkRules.next(leaves, 0, 1, 0, 1, 0).stop());
	}

	@Test
	void aOneHighGapIsPassed() {
		Grid gap = new Grid().set(1, 2, 0, Cell.SOLID);
		assertFalse(GravewalkRules.next(gap, 0, 1, 0, 1, 0).stops(), "the crawling body passes under a one-high gap");
		Grid lowStep = new Grid().set(1, 1, 0, Cell.SOLID).set(0, 2, 0, Cell.SOLID);
		assertEquals(Stop.WALL, GravewalkRules.next(lowStep, 0, 1, 0, 1, 0).stop(), "no room over the walker to climb");
	}

	@Test
	void itWalksSevenBlocksAndFiveDry() {
		assertEquals(7.0D, GravewalkRules.length(false), 1.0E-9D);
		assertEquals(5.0D, GravewalkRules.length(true), 1.0E-9D);
		int steps = GravewalkRules.PASSAGE_END - GravewalkRules.SINK_END;
		assertEquals(7.0D, steps * GravewalkRules.STEP, 1.0E-9D, "ten ticks of passage at 0.7 a tick");
		assertFalse(GravewalkRules.walked(4.9D, true));
		assertTrue(GravewalkRules.walked(4.9D + GravewalkRules.STEP, true));
		assertTrue(GravewalkRules.walked(7.0D, false));
		// The last stride is cut to end at the length: a dry walk ends at 5, never 5.6 (closing pass C4 B).
		assertEquals(0.7D, GravewalkRules.stepLength(0.0D, true), 1.0E-9D);
		assertEquals(0.1D, GravewalkRules.stepLength(4.9D, true), 1.0E-9D);
		assertEquals(0.0D, GravewalkRules.stepLength(5.0D, true), 1.0E-9D);
		assertEquals(0.7D, GravewalkRules.stepLength(6.3D, false), 1.0E-9D);
	}

	@Test
	void theRiseGrowsOneEachTenTicksLainToFive() {
		assertEquals(2.0F, GravewalkRules.riseDamage(0), 1.0E-6F);
		assertEquals(2.0F, GravewalkRules.riseDamage(9), 1.0E-6F);
		assertEquals(3.0F, GravewalkRules.riseDamage(10), 1.0E-6F);
		assertEquals(5.0F, GravewalkRules.riseDamage(30), 1.0E-6F);
		assertEquals(5.0F, GravewalkRules.riseDamage(90), 1.0E-6F);
	}

	@Test
	void theShelterRunsFromTickOneThroughThirteenOnly() {
		assertFalse(GravewalkRules.sheltered(GravewalkRules.phase(0), 0), "the press tick is not yet sheltered");
		for (int tick = 1; tick <= 13; tick++) {
			assertTrue(GravewalkRules.sheltered(GravewalkRules.phase(tick), tick), "tick " + tick);
		}
		assertFalse(GravewalkRules.sheltered(GravewalkRules.phase(14), 14));
		assertFalse(GravewalkRules.sheltered(Phase.LYING, 20), "lying under is hittable");
		assertTrue(GravewalkRules.unseen(Phase.LYING, 20), "lying under is still unseen");
		assertFalse(GravewalkRules.unseen(Phase.RISING, 15));
	}

	@Test
	void theCooldownIsSixtyFromThePress() {
		assertFalse(GravewalkRules.ready(59));
		assertTrue(GravewalkRules.ready(60));
		assertTrue(GravewalkRules.ready(Long.MAX_VALUE));
		assertTrue(GravewalkRules.takesPress(true, false, true, true));
		assertFalse(GravewalkRules.takesPress(false, false, true, true), "airborne: the plain rush");
		assertFalse(GravewalkRules.takesPress(true, true, true, true), "in water: the plain rush");
		assertFalse(GravewalkRules.takesPress(true, false, false, true), "soft footing: the plain rush");
		assertFalse(GravewalkRules.takesPress(true, false, true, false), "on cooldown: the plain rush");
	}

	@Test
	void aReleaseMidPassageChangesNothingAndTheWalkerLiesOnlyIfHeldAndPaidInFull() {
		assertEquals(Phase.PASSAGE, GravewalkRules.phase(8), "a release at tick 8 leaves the passage running");
		assertEquals(Phase.RISING, GravewalkRules.phase(GravewalkRules.PASSAGE_END), "it rises at 14");
		assertTrue(GravewalkRules.liesUnder(true, false));
		assertFalse(GravewalkRules.liesUnder(false, false));
		assertFalse(GravewalkRules.liesUnder(true, true), "short of blood: no lying under");
		assertTrue(GravewalkRules.risesFromLying(false, 3));
		assertTrue(GravewalkRules.risesFromLying(true, GravewalkRules.LIE_MAX));
		assertFalse(GravewalkRules.risesFromLying(true, GravewalkRules.LIE_MAX - 1));
		assertTrue(GravewalkRules.lyingPulseDue(0));
		assertFalse(GravewalkRules.lyingPulseDue(5));
		assertTrue(GravewalkRules.lyingPulseDue(10));
		assertEquals(12.0D, GravewalkRules.LIE_ML * 20.0D / GravewalkRules.LIE_CADENCE, 1.0E-9D, "12 mL a second: 1 Temper a second");
	}

	@Test
	void steeringTurnsAtMostSixDegreesATick() {
		double[] heading = GravewalkRules.steer(new double[] { 0.0D, 1.0D }, new double[] { 1.0D, 0.0D });
		double turned = Math.toDegrees(Math.acos(heading[1]));
		assertEquals(GravewalkRules.STEER_DEGREES, turned, 1.0E-6D);
		double[] small = GravewalkRules.steer(new double[] { 0.0D, 1.0D }, new double[] { Math.sin(Math.toRadians(2)), Math.cos(Math.toRadians(2)) });
		assertEquals(2.0D, Math.toDegrees(Math.acos(small[1])), 1.0E-6D, "a small turn is taken whole");
		assertTrue(GravewalkRules.drifted(8.6D));
		assertFalse(GravewalkRules.drifted(8.5D));
	}

	/**
	 * A client forgets a walk it heard nothing more of once the walk could no longer be running (closing review, finding
	 * 5): never sooner than the longest walk from what it heard, so a held walk lying under is never shown early, and
	 * never forever, so an onlooker who missed the end sees the walker again.
	 */
	@Test
	void aWalkHeardOfIsForgottenOnlyAfterItsLongestEnd() {
		long heard = 1_000L;
		int longest = GravewalkRules.PASSAGE_END + GravewalkRules.LIE_MAX + GravewalkRules.RISE_TICKS;
		assertEquals(longest, GravewalkRules.longestFrom(Phase.SINK), "pressed: the passage, the longest lie and the rise");
		assertEquals(longest, GravewalkRules.longestFrom(Phase.PASSAGE), "the passage's word is no later than the press's");
		assertEquals(GravewalkRules.LIE_MAX + GravewalkRules.RISE_TICKS, GravewalkRules.longestFrom(Phase.LYING));
		assertEquals(GravewalkRules.RISE_TICKS, GravewalkRules.longestFrom(Phase.RISING));
		assertEquals(0, GravewalkRules.longestFrom(Phase.DONE));
		for (Phase phase : Phase.values()) {
			long after = GravewalkRules.forgetAfter(phase, heard);
			assertEquals(heard + GravewalkRules.longestFrom(phase) + GravewalkRules.HEARD_MARGIN, after, phase.name());
			assertTrue(after < heard + 200L, phase + " is forgotten within ten seconds of the last word");
		}
		// The longest real walk, heard of only at its press, ends inside what the client keeps.
		int walkTicks = GravewalkRules.PASSAGE_END + GravewalkRules.LIE_MAX + GravewalkRules.RISE_TICKS;
		assertTrue(heard + walkTicks <= GravewalkRules.forgetAfter(Phase.SINK, heard), "a held walk is never cut short");
		assertTrue(GravewalkRules.HEARD_MARGIN > 0, "a late end still arrives before the walk is forgotten");
	}
}

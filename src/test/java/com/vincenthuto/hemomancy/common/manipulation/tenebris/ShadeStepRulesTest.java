package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperRules;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Tenebris): the shade step's numbers and rules. */
class ShadeStepRulesTest {
	private static final Vec3 NORTH = new Vec3(0.0D, 0.0D, -1.0D);

	@Test
	void thePressGoesTheWayItIsPressed() {
		assertEquals(ShadeStepRules.Kind.LOOK, ShadeStepRules.kind(0.0D, 0.0D), "no input goes along the look");
		assertEquals(ShadeStepRules.Kind.LOOK, ShadeStepRules.kind(1.0D, 0.0D));
		assertEquals(ShadeStepRules.Kind.LOOK, ShadeStepRules.kind(0.7D, 0.7D), "forward with a strafe still follows the look");
		assertEquals(ShadeStepRules.Kind.STRAFE, ShadeStepRules.kind(0.0D, 1.0D));
		assertEquals(ShadeStepRules.Kind.STRAFE, ShadeStepRules.kind(0.0D, -1.0D));
		assertEquals(ShadeStepRules.Kind.BACK, ShadeStepRules.kind(-1.0D, 0.0D));
		assertEquals(ShadeStepRules.Kind.BACK, ShadeStepRules.kind(-0.7D, 0.7D));
	}

	@Test
	void theInputIsReadAgainstTheFlatLook() {
		Vec3 look = new Vec3(0.0D, -0.5D, -1.0D);
		assertEquals(1.0D, ShadeStepRules.forward(NORTH, look), 1.0E-9D);
		assertEquals(-1.0D, ShadeStepRules.forward(NORTH.scale(-1.0D), look), 1.0E-9D);
		assertEquals(0.0D, ShadeStepRules.forward(new Vec3(1.0D, 0.0D, 0.0D), look), 1.0E-9D);
		assertEquals(1.0D, Math.abs(ShadeStepRules.strafe(new Vec3(1.0D, 0.0D, 0.0D), look)), 1.0E-9D);
	}

	@Test
	void theLookStepFollowsTheWholeLookAndTheStrafeLiesFlat() {
		Vec3 look = new Vec3(0.0D, 0.6D, 0.8D);
		Vec3 along = ShadeStepRules.direction(ShadeStepRules.Kind.LOOK, Vec3.ZERO, look);
		assertEquals(1.0D, along.dot(look), 1.0E-9D, "the look step rises and falls with the look");
		Vec3 strafe = ShadeStepRules.direction(ShadeStepRules.Kind.STRAFE, new Vec3(0.6D, 0.4D, 0.0D), look);
		assertEquals(0.0D, strafe.y, 1.0E-9D);
		assertEquals(1.0D, strafe.length(), 1.0E-9D);
		assertEquals(Vec3.ZERO, ShadeStepRules.direction(ShadeStepRules.Kind.BACK, NORTH, look), "the back press is Reversal's own");
	}

	@Test
	void theReachesAreEightAndFive() {
		assertEquals(8.0D, ShadeStepRules.reach(ShadeStepRules.Kind.LOOK), 1.0E-9D);
		assertEquals(5.0D, ShadeStepRules.reach(ShadeStepRules.Kind.STRAFE), 1.0E-9D);
	}

	@Test
	void aBackPressWithoutAReadyNearReversalIsThePlainRush() {
		assertEquals(ShadeStepRules.Back.REVERSAL, ShadeStepRules.back(true, true, true));
		assertEquals(ShadeStepRules.Back.RUSH, ShadeStepRules.back(false, true, true), "not unlocked");
		assertEquals(ShadeStepRules.Back.RUSH, ShadeStepRules.back(true, false, true), "resting");
		assertEquals(ShadeStepRules.Back.RUSH, ShadeStepRules.back(true, true, false), "nothing near to Obscure");
	}

	@Test
	void theRiseIsCappedUnlessPhantasmal() {
		assertTrue(ShadeStepRules.risesWithin(2.5D, false));
		assertTrue(ShadeStepRules.risesWithin(-4.0D, false), "a drop is never capped");
		assertFalse(ShadeStepRules.risesWithin(3.0D, false));
		assertTrue(ShadeStepRules.risesWithin(12.0D, true));
	}

	@Test
	void theLineIsSearchedFromTheFarEndBackToTwoBlocks() {
		List<Double> samples = ShadeStepRules.samples(8.0D);
		assertEquals(8.0D, samples.get(0), 1.0E-9D);
		assertEquals(2.0D, samples.get(samples.size() - 1), 1.0E-9D);
		for (int i = 1; i < samples.size(); i++) assertTrue(samples.get(i) < samples.get(i - 1), "far to near");
		assertEquals(6.5D, ShadeStepRules.samples(6.7D).get(0), 1.0E-9D, "a wall cuts the line where it stands");
		assertTrue(ShadeStepRules.samples(1.5D).isEmpty(), "no landing nearer than two blocks");
	}

	@Test
	void theCrossUpTriesBehindTheBodyNearestFirstAndNeverPastAWall() {
		assertEquals(List.of(4.5D, 5.5D), ShadeStepRules.crossUp(3.0D, 8.0D));
		assertEquals(List.of(6.5D), ShadeStepRules.crossUp(5.0D, 7.0D), "the far spot is past the wall");
		assertTrue(ShadeStepRules.crossUp(7.0D, 8.0D).isEmpty());
	}

	@Test
	void aDryStepReachesItsShareNeverUnderThree() {
		assertEquals(8.0D, ShadeStepRules.dryReach(8.0D, 1.0D), 1.0E-9D);
		assertEquals(6.0D, ShadeStepRules.dryReach(8.0D, 0.75D), 1.0E-9D);
		assertEquals(3.0D, ShadeStepRules.dryReach(8.0D, 0.1D), 1.0E-9D);
		assertEquals(5.0D, ShadeStepRules.dryReach(5.0D, 1.4D), 1.0E-9D, "never past the reach");
	}

	@Test
	void theRushIsGuessedOnlyWhereEverySampleIsLit() {
		assertTrue(ShadeStepRules.predictsRush(new int[] {8, 12, 15}, false));
		assertFalse(ShadeStepRules.predictsRush(new int[] {8, 7, 15}, false), "one dark sample may be a landing");
		assertFalse(ShadeStepRules.predictsRush(new int[] {15, 15}, true), "mirrored shade may be a landing");
		assertTrue(ShadeStepRules.predictsRush(new int[0], false), "no line, no landing");
	}

	@Test
	void theStepCostsThirtyAndBurnsByItsPrice() {
		assertEquals(30.0D, ShadeStepRules.PRICE, 1.0E-9D);
		assertEquals(24, ShadeStepRules.COOLDOWN_TICKS);
		assertEquals(1.5F, TemperRules.pulseCost(ShadeStepRules.PRICE_CADENCE, ShadeStepRules.PRICE), 1.0E-6F);
	}

	@Test
	void theCueCountCarriesItsSideAndCrossing() {
		for (int side = 0; side <= 1; side++) {
			for (boolean crossed : new boolean[] {false, true}) {
				int count = ShadeStepRules.encode(side, crossed);
				assertTrue(count >= 1);
				assertEquals(side, ShadeStepRules.side(count));
				assertEquals(crossed, ShadeStepRules.crossed(count));
			}
		}
	}

	@Test
	void theLooksPhasesAreInOrder() {
		assertTrue(ShadeStepRules.RUN_START < ShadeStepRules.SINK_END);
		assertTrue(ShadeStepRules.SINK_END <= ShadeStepRules.RISE_START);
		assertTrue(ShadeStepRules.RISE_START < ShadeStepRules.RUN_END);
		assertTrue(ShadeStepRules.RUN_END < ShadeStepRules.RISE_END);
		assertTrue(ShadeStepRules.RISE_END < ShadeStepRules.FRAY_END);
	}
}

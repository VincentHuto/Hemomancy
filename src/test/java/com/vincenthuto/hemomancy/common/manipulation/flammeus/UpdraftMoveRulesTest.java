package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMoveRules.Form;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Flammeus): the Updraft's gestures, jets, hang, slam and the longest it floats. */
class UpdraftMoveRulesTest {
	private static final Set<Form> ALL = EnumSet.allOf(Form.class);

	@Test
	void theGesturePicksTheFormAndAnUnknownFormFallsToScalding() {
		assertEquals(Form.SCALDING, UpdraftMoveRules.gesture(false, 0.0F, ALL::contains));
		assertEquals(Form.SOARING, UpdraftMoveRules.gesture(false, -45.0F, ALL::contains), "looking up more than 40 degrees");
		assertEquals(Form.SCALDING, UpdraftMoveRules.gesture(false, -35.0F, ALL::contains));
		assertEquals(Form.EXPULSIVE, UpdraftMoveRules.gesture(true, -80.0F, ALL::contains), "sneaking wins over looking up");
		assertEquals(Form.SCALDING, UpdraftMoveRules.gesture(true, 0.0F, form -> form != Form.EXPULSIVE));
		assertEquals(Form.SCALDING, UpdraftMoveRules.gesture(false, -60.0F, form -> form != Form.SOARING));
	}

	@Test
	void eachFormHasItsJetPriceAndCooldown() {
		assertJet(Form.SCALDING, 8, 0.9D, 0.05D, 30.0D, 40, "scalding_updraft");
		assertJet(Form.SOARING, 12, 1.1D, 0.03D, 40.0D, 50, "soaring_updraft");
		assertJet(Form.EXPULSIVE, 3, 0.6D, 0.05D, 45.0D, 60, "expulsive_updraft");
	}

	private static void assertJet(Form form, int ticks, double cap, double steer, double price, int cooldown, String owner) {
		assertEquals(ticks, form.jetTicks);
		assertEquals(cap, form.cap, 1.0E-9D);
		assertEquals(steer, form.steer, 1.0E-9D);
		assertEquals(price, form.price, 1.0E-9D);
		assertEquals(cooldown, form.cooldownTicks);
		assertEquals(owner, form.owner);
	}

	@Test
	void theJetLiftsAtOnceThenThrustsToItsCap() {
		assertEquals(0.42D, UpdraftMoveRules.lift(0.0D), 1.0E-9D, "a jump's lift on the first tick");
		assertEquals(0.6D, UpdraftMoveRules.lift(0.6D), 1.0E-9D, "never slower than it already rose");
		assertEquals(0.66D, UpdraftMoveRules.thrust(0.5D, 0.9D, 1.0D), 1.0E-9D, "0.16 a tick under the cap");
		assertEquals(0.9D, UpdraftMoveRules.thrust(0.85D, 0.9D, 1.0D), 1.0E-9D, "held to the cap");
		assertEquals(1.0D, UpdraftMoveRules.thrust(1.0D, 0.9D, 1.0D), 1.0E-9D, "no thrust over the cap");
		assertEquals(0.38D, UpdraftMoveRules.thrust(0.3D, 0.9D, 0.5D), 1.0E-9D, "a dry jet thrusts at its work share");
		assertEquals(0.45D, UpdraftMoveRules.thrust(0.4D, 0.9D, 0.5D), 1.0E-9D, "and burns to a lower cap");
		double top = UpdraftMoveRules.jetTop(Form.SCALDING);
		assertTrue(top > 0.85D && top <= 0.9D, "the Scalding jet rises to near its cap: " + top);
	}

	@Test
	void steeringIsAlongTheWalkingInputLaidFlat() {
		Vec3 steer = UpdraftMoveRules.steer(new Vec3(3.0D, 2.0D, 4.0D), 0.05D);
		assertEquals(0.0D, steer.y, 1.0E-9D);
		assertEquals(0.05D, steer.length(), 1.0E-9D);
		assertEquals(Vec3.ZERO, UpdraftMoveRules.steer(Vec3.ZERO, 0.05D), "standing still steers nothing");
	}

	@Test
	void theHangPulsesThreeTimesAndBanksStoke() {
		int pulses = 0;
		for (int tick = 0; tick < UpdraftMoveRules.HANG_MAX_TICKS; tick++) if (UpdraftMoveRules.hangPulseDue(tick)) pulses++;
		assertEquals(3, pulses, "pulses at hang ticks 0, 10 and 20");
		int stoke = 0;
		for (int i = 0; i < 5; i++) stoke = UpdraftMoveRules.stoke(stoke);
		assertEquals(3, stoke, "stoke 1 to 3");
		assertEquals(0.5D, UpdraftMoveRules.HANG_KEEP, 1.0E-9D, "horizontal speed halved each hang tick");
	}

	@Test
	void theSlamGrowsWithStoke() {
		assertEquals(1.5D, UpdraftMoveRules.slamRadius(0), 1.0E-9D);
		assertEquals(3.0D, UpdraftMoveRules.slamRadius(3), 1.0E-9D);
		assertEquals(4.0F, UpdraftMoveRules.slamDamage(3), 1.0E-6F);
		assertEquals(100, UpdraftMoveRules.slamSearingTicks(3));
		assertEquals(1.4D, UpdraftMoveRules.PLUNGE_SPEED, 1.0E-9D);
	}

	@Test
	void theLongestFloatStaysWellUnderTheKick() {
		int longest = UpdraftMoveRules.longestFloat();
		assertTrue(longest < UpdraftMoveRules.FLOAT_LIMIT, "the longest Updraft floats " + longest + " ticks");
		assertTrue(UpdraftMoveRules.FLOAT_LIMIT < UpdraftMoveRules.FLOATING_KICK_TICKS);
	}

	@Test
	void temperIsReadByBand() {
		for (Form form : Form.values()) {
			double perSecond = UpdraftMoveRules.mlPerSecond(form);
			assertTrue(perSecond >= 14.0D && perSecond <= 16.0D, form + " costs " + perSecond + " mL/s");
		}
		// 6 mL every 10 ticks is 12 mL/s (the design's 36 mL/s contradicted its own pulse and cadence).
		assertEquals(12.0D, UpdraftMoveRules.hangMlPerSecond(), 1.0E-9D);
	}

	@Test
	void theCuesCarryFormStokeAndPlunge() {
		assertEquals(1, UpdraftMoveRules.launchCue(Form.SCALDING));
		assertEquals(3, UpdraftMoveRules.launchCue(Form.EXPULSIVE));
		assertEquals(4, UpdraftMoveRules.hangCue(3, false));
		assertEquals(12, UpdraftMoveRules.hangCue(3, true));
		assertEquals(2, UpdraftMoveRules.slamCue(1));
	}
}

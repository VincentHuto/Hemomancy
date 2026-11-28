package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Blood moveset, stage 3 (Flammeus): the looks' timelines and cue readings, kept apart from any drawing. */
class FlammeusVisualRulesTest {
	@Test
	void cauteryTonguesGrowWithTheHeatAndTheArmFollowsTheLook() {
		assertEquals(CauteryVisualRules.MIN_TONGUES, CauteryVisualRules.tongues(0));
		assertEquals(CauteryVisualRules.MAX_TONGUES, CauteryVisualRules.tongues(12));
		assertEquals(1.0D, CauteryVisualRules.raised(CauteryVisualRules.RAISE_END), 1.0E-9D);
		assertTrue(CauteryVisualRules.armAngle(-60.0D) > CauteryVisualRules.armAngle(0.0D), "looking up raises the palm");
		assertTrue(CauteryVisualRules.armAngle(90.0D) >= CauteryVisualRules.ARM_MIN && CauteryVisualRules.armAngle(-90.0D) <= CauteryVisualRules.ARM_MAX);
		// Facing +z (yaw 0), level: the palm is in front of the shoulder and to the guarding side.
		double[] shoulder = CauteryVisualRules.shoulder(0.0D, false, 1.0D, -1);
		double[] palm = CauteryVisualRules.alongArm(0.0D, 0.0D, false, 1.0D, -1, 1.0D, 1.0D);
		assertTrue(palm[2] > shoulder[2] + 0.4D, "the palm is held out ahead");
		assertEquals(shoulder[0], palm[0], 1.0E-9D);
		assertTrue(shoulder[0] > 0.0D, "the left arm sits on +x when facing +z");
	}

	@Test
	void cauteryVentStandsItsTonguesAfterTheSplashAndFrays() {
		int flight = CauteryVisualRules.flight(4.0D);
		assertEquals(2, flight, "two blocks a tick");
		assertEquals(0.0D, CauteryVisualRules.standing(CauteryVisualRules.SPLASH_TICKS, flight), 1.0E-9D);
		assertEquals(1.0D, CauteryVisualRules.standing(CauteryVisualRules.SPLASH_TICKS + CauteryVisualRules.TONGUES_TICKS, flight), 1.0E-9D);
		assertEquals(0.0D, CauteryVisualRules.standing(CauteryVisualRules.FRAY_END - flight, flight), 1.0E-9D);
		assertEquals(1.0D, CauteryVisualRules.fray(CauteryVisualRules.FRAY_END - flight, flight), 1.0E-9D);
		assertEquals(1.0D, CauteryVisualRules.thrown(flight, flight), 1.0E-9D);
	}

	@Test
	void updraftCuesReadBackTheirFormAndStoke() {
		for (UpdraftMoveRules.Form form : UpdraftMoveRules.Form.values())
			assertEquals(form, UpdraftVisualRules.launchForm(UpdraftMoveRules.launchCue(form)));
		for (int stoke = 0; stoke <= UpdraftMoveRules.MAX_STOKE; stoke++) {
			assertFalse(UpdraftVisualRules.plunging(UpdraftMoveRules.hangCue(stoke, false)));
			assertTrue(UpdraftVisualRules.plunging(UpdraftMoveRules.hangCue(stoke, true)));
			assertEquals(stoke, UpdraftVisualRules.hangStoke(UpdraftMoveRules.hangCue(stoke, false)));
			assertEquals(stoke, UpdraftVisualRules.hangStoke(UpdraftMoveRules.hangCue(stoke, true)));
			assertEquals(stoke, UpdraftVisualRules.slamStoke(UpdraftMoveRules.slamCue(stoke)));
		}
		assertTrue(UpdraftVisualRules.jetLength(UpdraftMoveRules.Form.SOARING) > UpdraftVisualRules.jetLength(UpdraftMoveRules.Form.SCALDING));
		assertTrue(UpdraftVisualRules.trailLength(UpdraftMoveRules.Form.SOARING) > UpdraftVisualRules.trailLength(UpdraftMoveRules.Form.SCALDING));
	}

	@Test
	void updraftTimelinesBurnTheJetThenFrayAndShudderOnEachPulse() {
		UpdraftMoveRules.Form form = UpdraftMoveRules.Form.SCALDING;
		assertEquals(1.0D, UpdraftVisualRules.burning(form.jetTicks, form), 1.0E-9D);
		assertEquals(0.0D, UpdraftVisualRules.burning(form.jetTicks + 3, form), 1.0E-9D);
		assertEquals(0.0D, UpdraftVisualRules.trailing(form.jetTicks + UpdraftMoveRules.TRAIL_TICKS + UpdraftMoveRules.FRAY_TICKS, form), 1.0E-9D);
		assertEquals(1.0D, UpdraftVisualRules.shudder(UpdraftMoveRules.HANG_PULSE_EVERY), 1.0E-9D);
		assertEquals(0.0D, UpdraftVisualRules.shudder(UpdraftMoveRules.HANG_PULSE_EVERY + UpdraftVisualRules.SHUDDER_TICKS), 1.0E-9D);
		assertTrue(UpdraftVisualRules.tailLength(UpdraftMoveRules.PLUNGE_SPEED) > UpdraftVisualRules.tailLength(0.0D));
		assertEquals(0.0D, UpdraftVisualRules.slamStanding(UpdraftVisualRules.SLAM_FRAY_END), 1.0E-9D);
		assertEquals(1.0D, UpdraftVisualRules.slamStanding(UpdraftVisualRules.SLAM_TONGUES_END), 1.0E-9D);
		assertTrue(UpdraftVisualRules.slamTongues(3) > UpdraftVisualRules.slamTongues(0));
	}

	@Test
	void vitricCuesReadBackTheirPulsesAndFlags() {
		for (int pulses = 0; pulses <= 4; pulses++) {
			double charge = pulses * VitricSeedRules.CHARGE_PER_PULSE;
			assertEquals(pulses, VitricSeedVisualRules.pulses(VitricSeedRules.seedCue(charge, false)));
			assertEquals(pulses, VitricSeedVisualRules.pulses(VitricSeedRules.seedCue(charge, true)));
			assertFalse(VitricSeedVisualRules.annealed(VitricSeedRules.seedCue(charge, false)));
			assertTrue(VitricSeedVisualRules.annealed(VitricSeedRules.seedCue(charge, true)));
			for (boolean spent : new boolean[] { false, true })
				for (boolean guttered : new boolean[] { false, true }) {
					int count = VitricSeedRules.burstCue(charge, spent, guttered);
					assertEquals(pulses, VitricSeedVisualRules.burstPulses(count));
					assertEquals(spent, VitricSeedVisualRules.spent(count));
					assertEquals(guttered, VitricSeedVisualRules.guttered(count));
				}
		}
	}

	@Test
	void vitricBeadSwellsAndItsBurstFlashesThenThrowsThenFrays() {
		assertEquals(0.0D, VitricSeedVisualRules.radius(1.0D, 0.0D), 1.0E-9D, "nothing before it forms");
		assertEquals(VitricSeedVisualRules.MAX_RADIUS, VitricSeedVisualRules.radius(1.0D, VitricSeedVisualRules.FORM_END), 1.0E-9D);
		assertEquals(VitricSeedVisualRules.MIN_RADIUS, VitricSeedVisualRules.radius(0.0D, VitricSeedVisualRules.FORM_END), 1.0E-9D);
		assertTrue(VitricSeedVisualRules.spines(4) > VitricSeedVisualRules.spines(0));
		assertTrue(VitricSeedVisualRules.burstSpines(1) < VitricSeedVisualRules.burstSpines(4), "a pop throws fewer spines");
		assertEquals(0.0D, VitricSeedVisualRules.flown(VitricSeedVisualRules.FLASH_END), 1.0E-9D);
		assertEquals(1.0D, VitricSeedVisualRules.flown(VitricSeedVisualRules.SPINES_END), 1.0E-9D);
		assertEquals(1.0D, VitricSeedVisualRules.frayed(VitricSeedVisualRules.BURST_END), 1.0E-9D);
		assertEquals(0.0D, VitricSeedVisualRules.flash(VitricSeedVisualRules.FLASH_END), 1.0E-9D);
		assertEquals(1.0D, VitricSeedVisualRules.tick(0.0D), 1.0E-9D);
		assertEquals(0.0D, VitricSeedVisualRules.tick(5.0D), 1.0E-9D);
	}
}

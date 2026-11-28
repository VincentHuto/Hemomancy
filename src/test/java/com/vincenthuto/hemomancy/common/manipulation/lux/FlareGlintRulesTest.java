package com.vincenthuto.hemomancy.common.manipulation.lux;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The glint: its hit by light, its bank off a face, its prices, its cooldown, its credit and its cue. */
class FlareGlintRulesTest {
	private static final double EPS = 1.0E-9D;

	@Test
	void aLitBodyTakesMoreThanAnUnlitOne() {
		assertEquals(1.5F, FlareGlintRules.damage(false), 1.0E-6F);
		assertEquals(2.0F, FlareGlintRules.damage(true), 1.0E-6F);
	}

	@Test
	void aWallBanksTheNeedleOnTheMirroredHeading() {
		Vec3 heading = new Vec3(1.0D, 0.0D, 1.0D).normalize();
		Vec3 banked = FlareGlintRules.bank(heading, new Vec3(-1.0D, 0.0D, 0.0D));
		assertEquals(-heading.x, banked.x, EPS);
		assertEquals(heading.z, banked.z, EPS);
		assertEquals(1.0D, banked.length(), EPS);
		Vec3 start = FlareGlintRules.bankStart(new Vec3(4.0D, 1.0D, 4.0D), new Vec3(-1.0D, 0.0D, 0.0D));
		assertTrue(start.x < 4.0D, "the banked leg does not start off the face it left");
		assertEquals(8.0D, FlareGlintRules.BANK_REACH, EPS);
		assertTrue(FlareGlintRules.BANK_REACH < FlareGlintRules.REACH);
	}

	@Test
	void aBankedHitLightsLonger() {
		assertEquals(60, FlareGlintRules.illuminatedTicks(false));
		assertEquals(120, FlareGlintRules.illuminatedTicks(true));
	}

	@Test
	void aMissPaysLess() {
		assertEquals(5.0D, FlareGlintRules.price(true), EPS);
		assertEquals(2.0D, FlareGlintRules.price(false), EPS);
	}

	@Test
	void theCooldownIsTwelveTicks() {
		assertTrue(FlareGlintRules.ready(-1L, 0L));
		assertFalse(FlareGlintRules.ready(100L, 111L));
		assertTrue(FlareGlintRules.ready(100L, 112L));
	}

	@Test
	void sevenPaidTapsCreditOneUseAndOneDoesNot() {
		assertEquals(0, FlareGlintRules.creditedUses(0));
		int banked = 0;
		int credited = 0;
		for (int tap = 0; tap < 7; tap++) {
			credited += FlareGlintRules.creditedUses(banked);
			banked += FlareGlintRules.BANKED_TICKS;
		}
		assertEquals(1, credited);
	}

	@Test
	void theCueCarriesItsLegTheBankAndTheOutcome() {
		for (FlareGlintRules.Outcome outcome : FlareGlintRules.Outcome.values()) {
			for (boolean second : new boolean[] {false, true}) {
				int cue = FlareGlintRules.cue(second, true, outcome);
				assertEquals(second, FlareGlintRules.secondLeg(cue));
				assertTrue(FlareGlintRules.banked(cue));
				assertEquals(outcome, FlareGlintRules.outcome(cue));
			}
		}
		assertFalse(FlareGlintRules.banked(FlareGlintRules.cue(false, false, FlareGlintRules.Outcome.MISS)));
	}

	@Test
	void theLookStrikesHoldsThenFrays() {
		assertEquals(1.0D, FlareGlintRules.strike(1.0D), EPS);
		assertEquals(0.0D, FlareGlintRules.fray(FlareGlintRules.HOLD_END), EPS);
		assertEquals(1.0D, FlareGlintRules.fray(FlareGlintRules.FRAY_END), EPS);
	}

	@Test
	void theRevealReachesTwentyFourAndSparesBosses() {
		assertEquals(24.0D, FlareRevealRules.range(1.0D, 1.0D), EPS);
		assertEquals(24.0D * 1.5D * 1.2D, FlareRevealRules.range(1.5D, 1.2D), EPS);
		assertTrue(FlareRevealRules.strips(false));
		assertFalse(FlareRevealRules.strips(true));
	}
}

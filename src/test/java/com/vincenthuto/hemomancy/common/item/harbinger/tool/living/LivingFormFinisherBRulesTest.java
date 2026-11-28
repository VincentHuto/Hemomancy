package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The weapon forms' heavy finishers (2026-11-28), finishers B: the Crossbow, the Spear, the Sickle and the Claws. */
final class LivingFormFinisherBRulesTest {
	private static final UUID PLAIN = new UUID(0L, 1L);
	private static final UUID CHARGED = new UUID(0L, 2L);

	// ── The Crossbow: the chain along Disrupted bodies ──

	@Test
	void aDisruptedBodyAddsOneHopALevelUpToTheCap() {
		assertEquals(LivingCrossbowChainRules.MAX_HOPS, LivingCrossbowChainRules.hopBudget(LivingCrossbowChainRules.MAX_HOPS, 0));
		assertEquals(4, LivingCrossbowChainRules.hopBudget(3, 1));
		assertEquals(6, LivingCrossbowChainRules.hopBudget(3, 3));
		assertEquals(LivingCrossbowChainRules.MAX_CHAIN_HOPS, LivingCrossbowChainRules.hopBudget(7, 5));
	}

	@Test
	void theChainTakesADisruptedBodyBeforeANearerPlainOne() {
		var candidates = List.of(
				new LivingCrossbowChainRules.Candidate(PLAIN, 1.0D, 0.0D, 0.0D, true, true, 0),
				new LivingCrossbowChainRules.Candidate(CHARGED, 4.0D, 0.0D, 0.0D, true, true, 2));
		assertEquals(CHARGED, LivingCrossbowChainRules.nextHop(candidates, 0, 0, 0, Set.of()).id());
		assertEquals(PLAIN, LivingCrossbowChainRules.nextHop(candidates, 0, 0, 0, Set.of(CHARGED)).id());
	}

	@Test
	void aHopTheDisruptedBoughtLandsOnlyOnADisruptedBody() {
		assertFalse(LivingCrossbowChainRules.onlyAlongDisrupted(LivingCrossbowChainRules.MAX_HOPS - 1));
		assertTrue(LivingCrossbowChainRules.onlyAlongDisrupted(LivingCrossbowChainRules.MAX_HOPS));
		var plainOnly = List.of(new LivingCrossbowChainRules.Candidate(PLAIN, 1.0D, 0.0D, 0.0D, true, true, 0));
		assertNull(LivingCrossbowChainRules.nextHop(plainOnly, 0, 0, 0, Set.of(), true));
		assertEquals(PLAIN, LivingCrossbowChainRules.nextHop(plainOnly, 0, 0, 0, Set.of(), false).id());
	}

	@Test
	void plainHopsKeepTheirFalloffAndConductedHopsNeverDropBelowHalf() {
		assertEquals(7.5F, LivingCrossbowChainRules.chainDamage(10.0F, 0, false), 1.0E-4F);
		assertEquals(5.0F, LivingCrossbowChainRules.chainDamage(10.0F, 1, false), 1.0E-4F);
		assertEquals(2.5F, LivingCrossbowChainRules.chainDamage(10.0F, 2, false), 1.0E-4F);
		assertEquals(7.5F, LivingCrossbowChainRules.chainDamage(10.0F, 0, true), 1.0E-4F);
		assertEquals(5.0F, LivingCrossbowChainRules.chainDamage(10.0F, 2, true), 1.0E-4F);
		assertEquals(5.0F, LivingCrossbowChainRules.chainDamage(10.0F, 6, true), 1.0E-4F);
		// The plain chain still ends at three hops.
		assertEquals(0.0F, LivingCrossbowChainRules.damageForHop(10.0F, 3), 1.0E-4F);
		assertTrue(LivingCrossbowChainRules.conductRingRadius(3) > LivingCrossbowChainRules.conductRingRadius(1));
	}

	// ── The Spear: the lunge through lit bodies ──

	@Test
	void theLungePassesOnlyLitBodiesAndOnlySoMany() {
		assertTrue(LivingSpearLuxRules.lungePasses(true, 0));
		assertFalse(LivingSpearLuxRules.lungePasses(false, 0));
		assertFalse(LivingSpearLuxRules.lungePasses(true, LivingSpearLuxRules.LUNGE_MAX_PASSES));
		assertEquals(8.0F + LivingSpearLuxRules.LUNGE_LIGHT_STRIKE, LivingSpearLuxRules.lungeStrike(8.0F), 1.0E-4F);
		assertEquals(LivingSpearLuxRules.LUNGE_LIGHT_STRIKE, LivingSpearLuxRules.lungeStrike(-2.0F), 1.0E-4F);
	}

	// ── The Sickle: the hook's drain ──

	@Test
	void theDrainHealsByTheBankedNecrosisToItsCap() {
		assertEquals(0.0F, LivingSickleCombatRules.drainHeal(0.0F), 1.0E-4F);
		assertEquals(0.0F, LivingSickleCombatRules.drainHeal(Float.NaN), 1.0E-4F);
		assertEquals(5.0F, LivingSickleCombatRules.drainHeal(5.0F), 1.0E-4F);
		assertEquals(LivingSickleCombatRules.DRAIN_HEAL_CAP, LivingSickleCombatRules.drainHeal(40.0F), 1.0E-4F);
		assertTrue(LivingSickleCombatRules.drainCueRadius(LivingSickleCombatRules.DRAIN_HEAL_CAP)
				> LivingSickleCombatRules.drainCueRadius(1.0F));
	}

	// ── The Claws: the rake from behind ──

	@Test
	void aRakeIsFromBehindOnlyWithinTheBodysBackArc() {
		// A body facing south (+z): a raker due north of it is behind it, one due south is in front, one east is beside.
		assertTrue(LivingClawsRules.fromBehind(0.0F, 0.0D, -2.0D));
		assertFalse(LivingClawsRules.fromBehind(0.0F, 0.0D, 2.0D));
		assertFalse(LivingClawsRules.fromBehind(0.0F, 2.0D, 0.0D));
		// Fifty-nine degrees off its back is still behind; seventy is not.
		assertTrue(LivingClawsRules.fromBehind(0.0D, 1.0D, Math.sin(Math.toRadians(59)), -Math.cos(Math.toRadians(59))));
		assertFalse(LivingClawsRules.fromBehind(0.0D, 1.0D, Math.sin(Math.toRadians(70)), -Math.cos(Math.toRadians(70))));
		// A raker standing in the body has no side.
		assertFalse(LivingClawsRules.fromBehind(0.0F, 0.0D, 0.0D));
	}

	@Test
	void theFinisherMakesTheRakeCriticalWithoutLoweringABetterOne() {
		assertEquals(LivingClawsRules.CRITICAL_MULTIPLIER, LivingClawsRules.criticalMultiplier(1.0F), 1.0E-4F);
		assertEquals(2.0F, LivingClawsRules.criticalMultiplier(2.0F), 1.0E-4F);
	}
}

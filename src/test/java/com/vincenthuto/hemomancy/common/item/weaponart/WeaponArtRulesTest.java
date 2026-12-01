package com.vincenthuto.hemomancy.common.item.weaponart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

final class WeaponArtRulesTest {
	private static WeaponMove move(int chainWindow) {
		return new WeaponMove("test/l", 4, 2, 4, chainWindow, new HitShape.Ring(2), 1, 0, 0, 0, false, false);
	}

	private static HeldMove held(int min, int full) {
		return new HeldMove(move(0), min, full);
	}

	private static WeaponMoveset lightsOnly() {
		return new WeaponMoveset(List.of(move(5)), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
	}

	@Test
	void aPressInsideTheWindowTakesTheNextLink() {
		assertEquals(1, WeaponArtRules.nextLink(0, 3, move(5), 3));
	}

	@Test
	void aPressAfterTheWindowRestartsTheChain() {
		assertEquals(0, WeaponArtRules.nextLink(0, 6, move(5), 3));
	}

	@Test
	void theLastLinkRestartsTheChain() {
		assertEquals(0, WeaponArtRules.nextLink(2, 0, move(5), 3));
	}

	@Test
	void chargeBelowTheMinimumIsNothing() {
		assertEquals(0f, WeaponArtRules.chargeScale(14, held(15, 30)));
	}

	@Test
	void chargeRunsFromHalfToFull() {
		assertEquals(.5f, WeaponArtRules.chargeScale(15, held(15, 30)), 1e-4);
		assertEquals(.75f, WeaponArtRules.chargeScale(22.5f, held(15, 30)), 1e-4);
		assertEquals(1f, WeaponArtRules.chargeScale(40, held(15, 30)), 1e-4);
	}

	@Test
	void anEmptyGuardSlotClaimsNothing() {
		assertFalse(WeaponArtRules.claimsSneakUse(lightsOnly()));
		assertFalse(WeaponArtRules.claimsMovement(lightsOnly()));
	}

	@Test
	void aChannelClaimsSneakUse() {
		WeaponMoveset withChannel = new WeaponMoveset(List.of(move(5)), Optional.empty(), Optional.of(held(40, 40)),
				Optional.empty(), Optional.empty());
		assertTrue(WeaponArtRules.claimsSneakUse(withChannel));
	}

	@Test
	void aClickOnSomethingNotAliveStaysVanilla() {
		// An end crystal, a boat, an item frame: the weapon must still break them.
		assertTrue(WeaponArtRules.clickStaysVanilla(false, false, true, false));
		assertFalse(WeaponArtRules.clickStaysVanilla(false, false, true, true));
		assertFalse(WeaponArtRules.clickStaysVanilla(false, false, false, false));
	}

	@Test
	void aDiggingWeaponMinesTheBlockItAims() {
		assertTrue(WeaponArtRules.clickStaysVanilla(true, true, false, false));
		assertFalse(WeaponArtRules.clickStaysVanilla(true, false, false, false));
	}

	@Test
	void aStateChangeHoldsForItsTicks() {
		assertTrue(WeaponArtRules.changing(100L, 105, 10));
		assertFalse(WeaponArtRules.changing(100L, 110, 10));
		assertFalse(WeaponArtRules.changing(null, 105, 10));
	}

	@Test
	void aMovesetFindsEveryMoveById() {
		WeaponMove heavy = new WeaponMove("test/heavy", 4, 2, 4, 0, new HitShape.Ring(2), 1, 0, 0, 0, false, false);
		WeaponMoveset set = new WeaponMoveset(List.of(move(5)), Optional.of(new HeldMove(heavy, 10, 20)),
				Optional.empty(), Optional.empty(), Optional.empty());
		assertEquals(heavy, set.byId("test/heavy").orElseThrow());
		assertTrue(set.byId("test/none").isEmpty());
	}

	@Test
	void aMoveStrikesOnlyInsideItsWindow() {
		WeaponMove m = move(0);
		assertEquals(10, m.total());
		assertFalse(m.striking(3));
		assertTrue(m.striking(4));
		assertTrue(m.striking(5));
		assertFalse(m.striking(6));
	}
}

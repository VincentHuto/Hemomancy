package com.vincenthuto.hemomancy.common.mission.voyager;

import org.junit.jupiter.api.Test;

import static com.vincenthuto.hemomancy.common.mission.voyager.MnemonicDrowningRules.canTithe;
import static com.vincenthuto.hemomancy.common.mission.voyager.MnemonicDrowningRules.cost;
import static com.vincenthuto.hemomancy.common.mission.voyager.MnemonicDrowningRules.damage;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mnemonic Drowning (2026-12-10): the mark's two modifiers and the Mnemonist's tithe. */
class MnemonicDrowningRulesTest {
	@Test
	void theMarkRaisesCostByATenthAndCutsDamageByAFifth() {
		assertEquals(1.10, cost(true));
		assertEquals(1.0, cost(false));
		assertEquals(0.80, damage(true));
		assertEquals(1.0, damage(false));
	}

	@Test
	void theTitheNeedsTheMarkTheAmbergrisAndTheWholePrice() {
		assertTrue(canTithe(true, true, true));
		assertFalse(canTithe(false, true, true), "not marked");
		assertFalse(canTithe(true, false, true), "no ambergris");
		assertFalse(canTithe(true, true, false), "cannot pay in full");
		assertEquals(1500.0, MnemonicDrowningRules.TITHE_ML);
	}
}

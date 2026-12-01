package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.world.entity.player.Inventory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * No Living Staff form ever fills the off hand (the owner's request of 2026-11-30): the Claws show a claw in both hands
 * through the two-hand lock, and a player's arsenal is one stack, so an old second claw in the off hand is tidied away.
 */
class LivingStaffFormOffHandRulesTest {
	private static final int HOTBAR = 9;

	@Test
	void theOffHandNeverKeepsAnArsenalStackBesideTheHeldForm() {
		for (int selected = 0; selected < HOTBAR; selected++) {
			assertTrue(LivingStaffWeaponFormRules.keepsArsenalStack(selected, selected), "the held form must stay");
			assertFalse(LivingStaffWeaponFormRules.keepsArsenalStack(Inventory.SLOT_OFFHAND, selected),
					"an off-hand arsenal stack beside the held form must go");
		}
	}

	@Test
	void theFormRulesHoldNoPairedOffHandRule() {
		List<String> found = new ArrayList<>();
		for (Method method : LivingStaffWeaponFormRules.class.getDeclaredMethods()) {
			String name = method.getName().toLowerCase(Locale.ROOT);
			if (name.contains("paired") || name.contains("offhand")) found.add(method.getName());
		}
		assertEquals(List.of(), found, "no form fills the off hand; the Claws take it through the two-hand lock");
	}
}

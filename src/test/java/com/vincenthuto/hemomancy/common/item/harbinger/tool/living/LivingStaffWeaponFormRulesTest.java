package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import org.junit.jupiter.api.Test;

public final class LivingStaffWeaponFormRulesTest {
	private LivingStaffWeaponFormRulesTest() {
	}

	@Test
	void allChecksPass() {
		livingWeaponFormNamesAreRecognized();
		onlyTheAxeDigs();
	}

	private static void onlyTheAxeDigs() {
		assertTrue("axe digs", LivingStaffWeaponFormRules.isDiggingForm("conjure_axe"));
		assertFalse("the retired pickaxe is no form", LivingStaffWeaponFormRules.isDiggingForm("conjure_pickaxe"));
		assertFalse("blade does not dig", LivingStaffWeaponFormRules.isDiggingForm("conjure_blade"));
	}

	private static void livingWeaponFormNamesAreRecognized() {
		assertFalse("the pickaxe form is retired (2026-11-28)",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_pickaxe"));
		assertTrue("sickle form recognized",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_sickle"));
		assertTrue("blade form recognized",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_blade"));
		assertTrue("axe form recognized",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_axe"));
		assertTrue("spear form recognized",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_spear"));
		assertTrue("claws form recognized",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_claws"));
		assertTrue("crossbow form recognized",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_crossbow"));
		assertTrue("torch form recognized",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_torch"));
		assertTrue("flail form recognized",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_flail"));
		assertFalse("staff conjuration is not a weapon form",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_staff"));
		assertTrue("harpoon form recognized",
				LivingStaffWeaponFormRules.isStaffWeaponFormManip("conjure_harpoon"));
		assertTrue("the harpoon is the one form a fitting gives",
				LivingStaffWeaponFormRules.isFittingForm("conjure_harpoon"));
		assertFalse("a Temper's form is learned, not given by a fitting",
				LivingStaffWeaponFormRules.isFittingForm("conjure_spear"));
		assertFalse("the harpoon does not dig", LivingStaffWeaponFormRules.isDiggingForm("conjure_harpoon"));
	}

	private static void assertTrue(String label, boolean value) {
		if (!value) {
			throw new AssertionError(label);
		}
	}

	private static void assertFalse(String label, boolean value) {
		if (value) {
			throw new AssertionError(label);
		}
	}
}

package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The flick's rules (weapon forms in the moveset, 2026-11-28): each Temper's form, its price, its lockout, its refusals. */
class FormFlickRulesTest {
	@Test
	void everyTemperHasItsOwnFormAndPlainBloodHasNone() {
		Set<String> forms = new HashSet<>();
		for (EnumBloodTemper temper : EnumBloodTemper.values()) {
			FormFlickRules.formFor(temper).ifPresent(form -> {
				assertTrue(LivingStaffWeaponFormRules.isStaffWeaponFormManip(form.manipulation()), form.toString());
				assertTrue(forms.add(form.manipulation()), form + " is a second Temper's form");
			});
		}
		assertEquals(EnumSet.of(EnumBloodTemper.ANIMUS, EnumBloodTemper.FLAMMEUS, EnumBloodTemper.CONGEATIO,
				EnumBloodTemper.FERRIC, EnumBloodTemper.DUCTILIS, EnumBloodTemper.LUX, EnumBloodTemper.MORTEM,
				EnumBloodTemper.TENEBRIS), FormFlickRules.forms().keySet());
		assertTrue(FormFlickRules.formFor(null).isEmpty(), "plain blood has no form");
		assertEquals(LivingStaffWeaponFormRules.CONJURE_AXE, FormFlickRules.formFor(EnumBloodTemper.FERRIC).orElseThrow().manipulation(),
				"Ferric's form is the Axe");
		assertEquals(LivingStaffWeaponFormRules.CONJURE_SICKLE, FormFlickRules.formFor(EnumBloodTemper.MORTEM).orElseThrow().manipulation());
	}

	@Test
	void mortemsReasonNeverNamesTheSickleAndTheOthersNameTheirGraft() {
		assertEquals(FormFlickRules.VEILED, FormFlickRules.formFor(EnumBloodTemper.MORTEM).orElseThrow().unlearnedReason());
		assertFalse(FormFlickRules.VEILED.contains("sickle"));
		FormFlickRules.forms().forEach((temper, form) -> {
			if (temper != EnumBloodTemper.MORTEM) assertTrue(form.unlearnedReason().startsWith("flick_graft_"), temper.name());
		});
	}

	@Test
	void theFlickCostsTwentyAndWeaponsMasterAndTheFifthRingLowerIt() {
		assertEquals(20.0D, FormFlickRules.price(0, 0));
		assertEquals(20.0D, FormFlickRules.price(-1, 4), "a negative level and rings below five change nothing");
		assertEquals(16.0D, FormFlickRules.price(1, 0));
		assertEquals(4.0D, FormFlickRules.price(4, 0), "level four reaches the floor");
		assertEquals(4.0D, FormFlickRules.price(9, 0), "levels past four keep the floor");
		assertEquals(14.0D, FormFlickRules.price(1, 5), "the fifth ring takes a tenth off");
		assertEquals(2.0D, FormFlickRules.price(4, 5), "and lowers the floor");
	}

	@Test
	void twoFlicksAreTenTicksApart() {
		assertEquals(0, FormFlickRules.lockoutLeft(-1), "no flick yet");
		assertEquals(10, FormFlickRules.lockoutLeft(0));
		assertEquals(1, FormFlickRules.lockoutLeft(9));
		assertEquals(0, FormFlickRules.lockoutLeft(10));
	}

	@Test
	void gDecidesInItsOrder() {
		EnumBloodTemper ferric = EnumBloodTemper.FERRIC;
		assertReason(FormFlickRules.PLANTED, FormFlickRules.decide(false, false, true, false, -1, ferric, true));
		assertReason(FormFlickRules.SEATED, FormFlickRules.decide(false, false, false, true, -1, ferric, true));
		assertReason(FormFlickRules.NO_STAFF, FormFlickRules.decide(false, false, false, false, -1, ferric, true));
		FormFlickRules.Decision locked = FormFlickRules.decide(true, false, false, false, 3, ferric, true);
		assertReason(FormFlickRules.LOCKED, locked);
		assertEquals(7, locked.lockoutLeft());
		assertReason(FormFlickRules.LOCKED, FormFlickRules.decide(false, true, false, false, 3, ferric, true));
		assertEquals(FormFlickRules.Outcome.BACK, FormFlickRules.decide(false, true, false, false, 10, null, false).outcome(),
				"a form out always goes back, whatever the Cradle says now");
		assertReason(FormFlickRules.NO_TEMPER, FormFlickRules.decide(true, false, false, false, -1, null, false));
		assertReason("flick_graft_axe", FormFlickRules.decide(true, false, false, false, -1, ferric, false));
		assertReason(FormFlickRules.VEILED, FormFlickRules.decide(true, false, false, false, -1, EnumBloodTemper.MORTEM, false));
		FormFlickRules.Decision out = FormFlickRules.decide(true, false, false, false, -1, ferric, true);
		assertEquals(FormFlickRules.Outcome.OUT, out.outcome());
		assertEquals(LivingStaffWeaponFormRules.CONJURE_AXE, out.form());
		assertNull(out.reason());
	}

	// ── A fitting's form override (the Whalesong Scrimshaw, 2026-12-10) ──

	@Test
	void anOverrideGoesOutWithNoTemper() {
		var d = FormFlickRules.decide(true, false, false, false, 100, null, false, "conjure_harpoon");
		assertEquals(FormFlickRules.Outcome.OUT, d.outcome());
		assertEquals("conjure_harpoon", d.form());
	}

	@Test
	void anOverrideBeatsTheTempersFormAndItsUnlearnedRefusal() {
		var d = FormFlickRules.decide(true, false, false, false, 100, EnumBloodTemper.MORTEM, false, "conjure_harpoon");
		assertEquals("conjure_harpoon", d.form());
	}

	@Test
	void anOverrideStillObeysPlantedSeatedNoStaffAndLockout() {
		assertEquals(FormFlickRules.PLANTED, FormFlickRules.decide(true, false, true, false, 100, null, false, "conjure_harpoon").reason());
		assertEquals(FormFlickRules.SEATED, FormFlickRules.decide(true, false, false, true, 100, null, false, "conjure_harpoon").reason());
		assertEquals(FormFlickRules.NO_STAFF, FormFlickRules.decide(false, false, false, false, 100, null, false, "conjure_harpoon").reason());
		assertEquals(FormFlickRules.LOCKED, FormFlickRules.decide(true, false, false, false, 1, null, false, "conjure_harpoon").reason());
	}

	@Test
	void aFormThatIsOutStillFlicksBack() {
		assertEquals(FormFlickRules.Outcome.BACK, FormFlickRules.decide(true, true, false, false, 100, null, false, "conjure_harpoon").outcome());
	}

	@Test
	void noOverrideLeavesTheOldRulesAlone() {
		assertEquals(FormFlickRules.NO_TEMPER, FormFlickRules.decide(true, false, false, false, 100, null, false, null).reason());
	}

	private static void assertReason(String reason, FormFlickRules.Decision decision) {
		assertEquals(FormFlickRules.Outcome.REFUSED, decision.outcome());
		assertEquals(reason, decision.reason());
	}
}

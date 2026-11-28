package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperRules;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The searchlight's release: only a full-heat hold that ended on its focus looses the White Verdict. */
class FlareVerdictReleaseRulesTest {
	@Test
	void aFullHoldOnTheFocusLoosesTheVerdict() {
		assertTrue(FlareBeamRules.loosesVerdict(50, false, 50, 1.0D, true, true));
		assertTrue(FlareBeamRules.loosesVerdict(20, false, 10, 1.0D, true, true));
	}

	@Test
	void aQuickReleaseAtFullHeatOnlyCloses() {
		assertFalse(FlareBeamRules.loosesVerdict(3, true, 3, 1.0D, true, true));
		assertFalse(FlareBeamRules.loosesVerdict(30, true, 30, 1.0D, true, true), "a quick release loosed the Verdict");
	}

	@Test
	void aNineteenTickHoldDoesNotLoose() {
		assertFalse(FlareBeamRules.loosesVerdict(19, false, 19, 1.0D, true, true));
	}

	@Test
	void aHoldWhoseLastTenTicksLeftTheFocusDoesNotLoose() {
		assertFalse(FlareBeamRules.loosesVerdict(60, false, 9, 1.0D, true, true));
		assertFalse(FlareBeamRules.loosesVerdict(60, false, 60, 1.0D, false, true), "a focus out of the beam was judged");
	}

	@Test
	void heatFromTapsAloneNeverReachesTheVerdict() {
		double heat = 0.0D;
		for (int tap = 0; tap < 100; tap++) heat = LuxFocusRules.add(LuxFocusRules.Feed.GLINT, heat);
		for (int hit = 0; hit < 100; hit++) heat = LuxFocusRules.add(LuxFocusRules.Feed.RETURN, heat);
		assertFalse(FlareBeamRules.loosesVerdict(60, false, 60, heat, true, true));
		assertFalse(FlareBeamRules.primed(60, heat));
	}

	@Test
	void anUnknownOrCoolingVerdictKeepsTheHeat() {
		assertFalse(FlareBeamRules.loosesVerdict(60, false, 60, 1.0D, true, false));
	}

	@Test
	void theVerdictIsPaidAtItsOwnPriceAndBand() {
		assertEquals(735.0D, FlareBeamRules.VERDICT_PRICE, 1.0E-9D);
		// Read at its cadence the release's band burns what a Perfectus R cast burns.
		float burn = TemperRules.pulseCost(FlareBeamRules.VERDICT_CADENCE,
				SculptingRules.bloodPerSecond(FlareBeamRules.VERDICT_PRICE, FlareBeamRules.VERDICT_CADENCE));
		assertEquals(TemperRules.castCost(EnumManipulationRank.PERFECTUS), burn, 1.0E-6F);
		assertEquals(1.0F, FlareBeamRules.VERDICT_CHARGE, 1.0E-6F);
	}

	@Test
	void thePrimedBeamWantsFullHeatAndTenTicksOnTheFocus() {
		assertTrue(FlareBeamRules.primed(10, 1.0D));
		assertFalse(FlareBeamRules.primed(9, 1.0D));
		assertFalse(FlareBeamRules.primed(10, 0.99D));
	}
}

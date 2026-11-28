package com.vincenthuto.hemomancy.common.mission;

import com.vincenthuto.hemomancy.common.mission.vicar.FirstBloodcraftAssignment;
import com.vincenthuto.hemomancy.common.mission.vicar.FirstBloodcraftLedgerProgress;
import com.vincenthuto.hemomancy.support.EnglishText;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FirstBloodcraftLedgerProgressTest {
	private static final int PROOF = FirstBloodcraftLedgerProgress.ABSORPTION_PROOF_ML;

	@Test
	void absorptionAccumulatesAndProofsAreIndependentOfOrder() {
		var early = new FirstBloodcraftLedgerProgress(PROOF - 1, true, true, true, false);
		assertFalse(early.readyForVicar());
		assertEquals(3, early.completedProofs());
		var complete = new FirstBloodcraftLedgerProgress(PROOF, true, true, true, false);
		assertTrue(complete.readyForVicar());
		assertEquals(4, complete.completedProofs());
		assertFalse(new FirstBloodcraftLedgerProgress(900, true, false, true, false).readyForVicar());
		assertFalse(new FirstBloodcraftLedgerProgress(900, true, true, false, false).readyForVicar());
	}

	/** NQ-10-1 (2026-11-25): the owner lowered the D1 proof from 500 mL to 150 mL instead of building a blood font. */
	@Test
	void theAbsorptionProofIsOneHundredFiftyMillilitres() {
		assertEquals(150, PROOF);
		assertEquals(PROOF, FirstBloodcraftAssignment.PROOF_ML);
	}

	/** The Vicar says the proof aloud; his number moves with the code, and he sends a D1 player to living creatures. */
	@Test
	void theVicarSaysTheProofAndPointsAtLivingCreatures() {
		for (String key : List.of("hemomancy.vicar.blood_crafting.absorption", "hemomancy.vicar.neophyte.absorption_hint",
				"hemomancy.vicar.neophyte.degree_hint")) {
			String line = EnglishText.of(key);
			assertTrue(line.contains(PROOF + " mL"), key + " says " + PROOF + " mL: " + line);
			assertTrue(line.contains("living creature"), key + " names living creatures: " + line);
			assertFalse(line.contains("reservoir"), key + " sends no D1 player to a reservoir: " + line);
		}
		assertTrue(EnglishText.of("hemomancy.vicar.neophyte.absorption_hint.fresh").contains("Do not go looking for one"),
				"an unowned tank still counts, but the Vicar does not send anyone looking for one");
		assertTrue(EnglishText.of("screen.hemomancy.harbinger_assignment_ledger.step.fill_vessel").contains("%s mL"),
				"the ledger card takes the amount from the code");
	}
}

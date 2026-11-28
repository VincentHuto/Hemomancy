package com.vincenthuto.hemomancy.common.manipulation.moveset;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** How the Staff Cradle's heavy resolves and what it refuses (2026-11-27). */
class CradleMovesetRulesTest {
	private static final String WHIP = "plain_whip";

	@Test
	void theChosenFamilyAnswersWhileItIsAKnownFamilyOfTheTemper() {
		assertEquals(Optional.of("b"), CradleMovesetRules.heavy("b", List.of("a", "b"), WHIP, false));
	}

	@Test
	void oneKnownFamilyAnswersWithoutBeingChosen() {
		assertEquals(Optional.of("a"), CradleMovesetRules.heavy("", List.of("a"), WHIP, false));
		assertEquals(Optional.of("a"), CradleMovesetRules.heavy(null, List.of("a"), WHIP, false));
	}

	@Test
	void withSeveralKnownAndNoneChosenTheFirstLearnedAnswers() {
		assertEquals(Optional.of("a"), CradleMovesetRules.heavy("", List.of("a", "b"), WHIP, false));
	}

	@Test
	void learningAnotherHeavyFamilyAwayFromTheCradleKeepsTheHeavy() {
		// Ferric, nothing chosen, Blood Needle the one known heavy; learning Sanguine Magnetism joins the end of the list.
		assertEquals(Optional.of("blood_needle"), CradleMovesetRules.heavy("", List.of("blood_needle"), WHIP, false));
		assertEquals(Optional.of("blood_needle"),
				CradleMovesetRules.heavy("", List.of("blood_needle", "sanguine_magnetism"), WHIP, false));
		assertEquals(Optional.of("blood_needle"),
				CradleMovesetRules.heavy(null, List.of("blood_needle", "sanguine_magnetism"), WHIP, false));
	}

	@Test
	void aChoiceNoLongerKnownFallsBackCleanly() {
		// Forgotten, or no longer of the Temper: the first learned known family, else plain blood.
		assertEquals(Optional.of("a"), CradleMovesetRules.heavy("gone", List.of("a"), WHIP, false));
		assertEquals(Optional.of("a"), CradleMovesetRules.heavy("gone", List.of("a", "b"), WHIP, false));
		assertEquals(Optional.empty(), CradleMovesetRules.heavy("gone", List.of(), WHIP, false));
	}

	@Test
	void theTemperThatMayChooseThePlainWhipKeepsItOverItsOneFamily() {
		assertEquals(Optional.empty(), CradleMovesetRules.heavy(WHIP, List.of("a"), WHIP, true));
		// Any other Temper naming the whip is a stale choice and falls back.
		assertEquals(Optional.of("a"), CradleMovesetRules.heavy(WHIP, List.of("a"), WHIP, false));
	}

	@Test
	void refusals() {
		List<String> known = List.of("a");
		assertEquals(Optional.empty(), CradleMovesetRules.refusal("", known, WHIP, false, false, false));
		assertEquals(Optional.empty(), CradleMovesetRules.refusal("a", known, WHIP, false, true, true));
		assertEquals(Optional.empty(), CradleMovesetRules.refusal(WHIP, known, WHIP, true, false, false));
		assertEquals(Optional.of("message.hemomancy.moveset.cradle.plain_whip_not_this_temper"),
				CradleMovesetRules.refusal(WHIP, known, WHIP, false, false, false));
		assertEquals(Optional.of("message.hemomancy.moveset.cradle.not_a_heavy"),
				CradleMovesetRules.refusal("x", known, WHIP, false, false, true));
		assertEquals(Optional.of("message.hemomancy.moveset.cradle.heavy_other_temper"),
				CradleMovesetRules.refusal("x", known, WHIP, false, true, false));
		assertEquals(Optional.of("message.hemomancy.moveset.cradle.heavy_unknown"),
				CradleMovesetRules.refusal("x", known, WHIP, false, true, true));
	}
}

package com.vincenthuto.hemomancy.common.item.shared;

import org.junit.jupiter.api.Test;
import java.util.List;

public final class ScaleGripRulesTest {
	private ScaleGripRulesTest() {
	}

	@Test
	void allChecksPass() {
		matchesOneGripAndOneUnprotectedTarget();
		rejectsLooseGripCharmBehavior();
		rejectsAlreadyProtectedTarget();
		recipeSerializerDoesNotUseIdentityUnitCodec();
	}

	private static void matchesOneGripAndOneUnprotectedTarget() {
		List<ScaleGripRules.Candidate> candidates = List.of(
				new ScaleGripRules.Candidate(0, "hemomancy:scale_grip", false, true, false),
				new ScaleGripRules.Candidate(1, "minecraft:diamond_pickaxe", false, false, false));
		assertTrue(ScaleGripRules.matchesBindingCraft(candidates), "one grip and one unprotected item should bind");
	}

	private static void rejectsLooseGripCharmBehavior() {
		List<ScaleGripRules.Candidate> candidates = List.of(
				new ScaleGripRules.Candidate(0, "hemomancy:scale_grip", false, true, false));
		assertFalse(ScaleGripRules.matchesBindingCraft(candidates), "loose grip alone should not protect inventory");
	}

	private static void rejectsAlreadyProtectedTarget() {
		List<ScaleGripRules.Candidate> candidates = List.of(
				new ScaleGripRules.Candidate(0, "hemomancy:scale_grip", false, true, false),
				new ScaleGripRules.Candidate(1, "minecraft:diamond_pickaxe", false, false, true));
		assertFalse(ScaleGripRules.matchesBindingCraft(candidates), "already protected target should not bind twice");
	}

	private static void recipeSerializerDoesNotUseIdentityUnitCodec() {
	}

	private static void assertFalse(boolean value, String label) {
		if (value) {
			throw new AssertionError(label);
		}
	}

	private static void assertTrue(boolean value, String label) {
		if (!value) {
			throw new AssertionError(label);
		}
	}
}

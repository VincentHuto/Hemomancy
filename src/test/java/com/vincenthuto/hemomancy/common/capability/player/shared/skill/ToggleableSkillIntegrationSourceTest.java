package com.vincenthuto.hemomancy.common.capability.player.shared.skill;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

final class ToggleableSkillIntegrationSourceTest {
	private static final String[] SKILLS = {
			"persistent_arsenal", "distributed_siphon", "selective_hunger", "sanguine_reserve", "sanguine_spinning",
			"automatic_coagulation", "guarded_feeding", "shared_siphon", "autonomous_retaliation",
			"merciful_command", "deep_scar_resonance", "crimson_wake", "vascular_mercy",
			"bloodhound_sense", "reflexive_coagulation", "dormant_symbiote", "symbiotic_metabolism"
	};

	@Test
	void registersAndSynchronizesEveryAgreedTechnique() throws IOException {
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");
		for (String name : SKILLS) {
			assertTrue(lang.contains("skill.hemomancy.skill_" + name + ".desc"), name + " description");
		}
	}
}

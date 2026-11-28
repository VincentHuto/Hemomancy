package com.vincenthuto.hemomancy.common.entity.npc.dialogue;

import org.junit.jupiter.api.Test;
import java.io.IOException;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class VicarBloodCraftingAssignmentSourceTest {

	private VicarBloodCraftingAssignmentSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");

		assertContains("Blood crafting option has lang", lang, "hemomancy.dialogue.vicar.option.ask_about_blood_crafting");
		assertContains("First Bloodcraft main title has lang", lang,
				"screen.hemomancy.harbinger_assignment_ledger.first_bloodcraft.title");
		assertContains("Hermit Road side title has lang", lang,
				"screen.hemomancy.harbinger_assignment_ledger.hermit_road.side_title");
		assertContains("Fill vessel step has lang", lang, "screen.hemomancy.harbinger_assignment_ledger.step.fill_vessel");
		assertContains("Formation step has lang", lang, "screen.hemomancy.harbinger_assignment_ledger.step.project_formation");
		assertContains("Venous Stone step has lang", lang, "screen.hemomancy.harbinger_assignment_ledger.step.project_venous_stone");
	}
}

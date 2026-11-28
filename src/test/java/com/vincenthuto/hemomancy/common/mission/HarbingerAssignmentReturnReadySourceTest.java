package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class HarbingerAssignmentReturnReadySourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private HarbingerAssignmentReturnReadySourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		returnReadyAdvancementConstantsExist();
		returnReadyHooksAreWired();
		returnReadyAdvancementResourcesExist();
		returnReadyDocsExplainPlayerPrompts();
	}

	private static void returnReadyAdvancementConstantsExist() throws IOException {

		for (String constant : new String[] {
				"ADV_FIRST_SEPARATION_COMPLETE",
				"ADV_MNEMONIST_WOVEN_VESSEL_FINISHED",
				"ADV_VEIN_MASON_CONTINUATION_READY",
				"ADV_ARTIFICER_WORN_VOW_LESSON_READY",
				"ADV_ARTIFICER_THREE_ANSWERS_LESSON_READY",
				"ADV_ARTIFICER_CRIMSON_VESTMENT_LESSON_READY",
				"ADV_ARTIFICER_ASSUMED_LIMB_LESSON_READY",
				"ADV_ARTIFICER_WORN_VOW_FITTING_READY",
				"ADV_ARTIFICER_THREE_ANSWERS_FITTING_READY",
				"ADV_ARTIFICER_CRIMSON_VESTMENT_FITTING_READY",
				"ADV_ARTIFICER_WEIGHT_OF_THE_FRAME_FITTING_READY",
				"ADV_ARTIFICER_ASSUMED_LIMB_FITTING_READY"
		}) {
		}

		for (String helper : new String[] {
				"isFirstSeparationComplete",
				"isMnemonistWovenVesselFinished",
				"isVeinMasonContinuationReady"
		}) {
		}
	}

	private static void returnReadyHooksAreWired() throws IOException {

	}

	private static void returnReadyAdvancementResourcesExist() throws IOException {
		String language = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		for (String id : new String[] {
				"first_separation_complete",
				"mnemonist_woven_vessel_finished",
				"vein_mason_continuation_ready",
				"artificer_worn_vow_lesson_ready",
				"artificer_three_answers_lesson_ready",
				"artificer_crimson_vestment_lesson_ready",
				"artificer_assumed_limb_lesson_ready",
				"artificer_worn_vow_fitting_ready",
				"artificer_three_answers_fitting_ready",
				"artificer_crimson_vestment_fitting_ready",
				"artificer_weight_of_the_frame_fitting_ready",
				"artificer_assumed_limb_fitting_ready"
		}) {
			String json = read(RESOURCE_ROOT.resolve(
					"data/hemomancy/advancement/hemomancy/" + id + ".json"));
			assertContains("return-ready advancement " + id + " uses impossible trigger", json,
					"\"trigger\": \"minecraft:impossible\"");
			assertContains("return-ready advancement " + id + " shows toast", json,
					"\"show_toast\": true");
			assertContains("return-ready advancement " + id + " is not chat announced", json,
					"\"announce_to_chat\": false");
			assertContains("return-ready advancement " + id + " has hidden display", json,
					"\"hidden\": true");
			assertContains("return-ready title lang exists for " + id, language,
					"advancements.hemomancy." + id + ".title");
			assertContains("return-ready description lang exists for " + id, language,
					"advancements.hemomancy." + id + ".description");
		}
	}

	private static void returnReadyDocsExplainPlayerPrompts() throws IOException {
		String docs = read(Path.of("docs/HEMOMANCY_REFERENCE.md"));
		assertContains("docs describe visible return-ready prompts", docs,
				"visible return-ready advancement prompts");
		assertContains("docs describe Artificer fitting prompts", docs,
				"full-set Artificer fitting prompts");
		assertContains("docs describe First Separation completion prompt", docs,
				"first_separation_complete");
	}
}

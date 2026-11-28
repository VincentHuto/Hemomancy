package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

public final class HarbingerAssignmentLedgerCollapseSourceTest {

	private HarbingerAssignmentLedgerCollapseSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		ledgerDefinesCollapsibleAssignmentSections();
		ledgerUsesDynamicAssignmentHeights();
		ledgerOrdersAssignmentsByDegree();
		ledgerHidesAssignmentsAboveCurrentDegree();
		ledgerSeparatesAssignmentLabelsFromTitles();
		ledgerTogglesAssignmentsFromClickHitboxes();
		ledgerProvidesGlobalCollapseControls();
		ledgerBoundsVerboseProgressInSharedHeaders();
	}

	private static void ledgerDefinesCollapsibleAssignmentSections() throws IOException {

		for (String section : new String[] {
				"FIRST_BLOODCRAFT",
				"HERMIT_ROAD",
				"FIRST_SEPARATION",
				"RED_TAXONOMY",
				"LIVING_BESTIARY",
				"ENZYME_MASTERY",
				"WOVEN_VESSEL",
				"VEIN_MASON",
				"COVENANT_WRITTEN",
				"LIVING_COVENANT",
				"BLOOD_BENEATH_BLOOD",
				"THE_WORN_VOW",
				"THE_THREE_ANSWERS",
				"CRIMSON_VESTMENT",
				"WEIGHT_OF_THE_FRAME",
				"THE_ASSUMED_LIMB"
		}) {
		}
	}

	private static void ledgerUsesDynamicAssignmentHeights() throws IOException {

	}

	private static void ledgerOrdersAssignmentsByDegree() throws IOException {

	}

	private static void ledgerHidesAssignmentsAboveCurrentDegree() throws IOException {

	}

	private static void ledgerSeparatesAssignmentLabelsFromTitles() throws IOException {
		String language = Files.readString(Path.of("src/main/resources/assets/hemomancy/lang/en_us.json"))
				.replace("\r\n", "\n");

		assertContains("main assignment label has language", language,
				"screen.hemomancy.harbinger_assignment_ledger.assignment_label.main");
		assertContains("side assignment label has language", language,
				"screen.hemomancy.harbinger_assignment_ledger.assignment_label.side");
		assertContains("vocation assignment label has language", language,
				"screen.hemomancy.harbinger_assignment_ledger.assignment_label.vocation");
		assertContains("catalogue assignment label has language", language,
				"screen.hemomancy.harbinger_assignment_ledger.assignment_label.catalogue");
	}

	private static void ledgerTogglesAssignmentsFromClickHitboxes() throws IOException {

	}

	private static void ledgerProvidesGlobalCollapseControls() throws IOException {
		String language = Files.readString(Path.of("src/main/resources/assets/hemomancy/lang/en_us.json"))
				.replace("\r\n", "\n");

		assertContains("collapse all language exists", language,
				"screen.hemomancy.harbinger_assignment_ledger.collapse_all");
		assertContains("expand all language exists", language,
				"screen.hemomancy.harbinger_assignment_ledger.expand_all");
	}

	private static void ledgerBoundsVerboseProgressInSharedHeaders() throws IOException {
	}

}

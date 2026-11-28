package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class HarbingerAssignmentStructureSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private HarbingerAssignmentStructureSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		assignmentLedgerSeparatesMainAndSideAssignments();
		d1CentrifugeMainAssignmentExists();
	}

	private static void assignmentLedgerSeparatesMainAndSideAssignments() throws IOException {
		String language = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));
		String docs = read(Path.of("docs/HEMOMANCY_REFERENCE.md"));

		assertContains("ledger labels Taxonomy as side assignment", language,
				"screen.hemomancy.harbinger_assignment_ledger.red_taxonomy.side_title");
		assertContains("ledger labels Eightfold as side assignment", language,
				"screen.hemomancy.harbinger_assignment_ledger.enzyme_mastery.side_title");
		assertContains("reference docs name the opening Vicar work", docs, "opening Vicar chapter records four proofs");
		assertContains("reference docs place separation at D2", docs, "At Degree 2, the Harbinger Alchemist introduces **The First Separation**");
	}

	private static void d1CentrifugeMainAssignmentExists() throws IOException {
		String language = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		assertContains("first separation language title exists", language,
				"screen.hemomancy.harbinger_assignment_ledger.first_separation.title");
		assertContains("first separation advancement exists", read(RESOURCE_ROOT.resolve(
				"data/hemomancy/advancement/hemomancy/first_separation_started.json")),
				"advancements.hemomancy.first_separation_started.title");
	}
}

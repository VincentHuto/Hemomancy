package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public class AlchemistEnzymeMasteryAssignmentSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	@Test
	void allChecksPass() throws Exception {
		enzymeMasteryAssignmentExists();
	}

	private static void enzymeMasteryAssignmentExists() throws IOException {
		String language = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));
		String docs = read(Path.of("docs/HEMOMANCY_REFERENCE.md"));

		for (String enzyme : new String[] {
				"vivacious", "fervent", "neurotic", "incandescent",
				"ruinous", "frigid", "ferric", "umbral"
		}) {
			assertContains(enzyme + " enzyme mastery advancement json exists", read(RESOURCE_ROOT.resolve(
					"data/hemomancy/advancement/hemomancy/enzyme_mastery_" + enzyme + ".json")),
					"advancements.hemomancy.enzyme_mastery_" + enzyme + ".title");
		}

		assertContains("enzyme mastery language title exists", language,
				"screen.hemomancy.harbinger_assignment_ledger.enzyme_mastery.title");
		assertContains("enzyme mastery completion advancement exists", read(RESOURCE_ROOT.resolve(
				"data/hemomancy/advancement/hemomancy/enzyme_mastery_complete.json")),
				"advancements.hemomancy.enzyme_mastery_complete.title");
		assertContains("reference docs describe enzyme mastery", docs,
				"The Eightfold Centrifuge");
	}
}

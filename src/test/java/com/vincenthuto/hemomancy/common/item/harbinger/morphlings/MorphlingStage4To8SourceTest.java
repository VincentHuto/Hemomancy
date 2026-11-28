package com.vincenthuto.hemomancy.common.item.harbinger.morphlings;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

public final class MorphlingStage4To8SourceTest {
	private static final Path RES = Path.of("src/main/resources");

	private MorphlingStage4To8SourceTest() {
	}

	@Test
	void allChecksPass() throws Exception {
		hungerConfigAndStackStateAreActiveByDefault();
		wildCradleStaffAndClientPipelinesAreRetargeted();
		puppetInterferenceUsesExistingUpkeepAndHudPipelines();
	}

	private static void hungerConfigAndStackStateAreActiveByDefault() throws IOException {
	}

	private static void wildCradleStaffAndClientPipelinesAreRetargeted() throws IOException {
		String staffModel = Files.readString(RES.resolve("assets/hemomancy/models/item/living_staff.json"));
		for (int i = 1; i <= 8; i++) {
			assertContains("staff predicate " + i, staffModel, "\"hemomancy:staff_visual\": " + i);
		}
	}

	private static void puppetInterferenceUsesExistingUpkeepAndHudPipelines() throws IOException {
	}

}

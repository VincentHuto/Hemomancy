package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class FirstBloodcraftAssignmentSourceTest {
	private static final Path CLAIM_ADVANCEMENT = Path.of(
			"src/main/resources/data/hemomancy/advancement/hemomancy/first_bloodcraft_reward_claimed.json");

	private FirstBloodcraftAssignmentSourceTest() {
	}

	@Test
	void firstBloodcraftEligibilityRewardsAndClaimRecordExist() throws IOException {
		String advancement = read(CLAIM_ADVANCEMENT);

		assertContains("claim advancement is hidden", advancement, "\"hidden\": true");
		assertContains("claim advancement is granted only by code", advancement,
				"\"trigger\": \"minecraft:impossible\"");
	}

}

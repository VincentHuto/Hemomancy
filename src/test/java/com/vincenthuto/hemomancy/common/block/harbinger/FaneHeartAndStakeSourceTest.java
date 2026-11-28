package com.vincenthuto.hemomancy.common.block.harbinger;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

class FaneHeartAndStakeSourceTest {
	private static final Path STAKE_ITEM_MODEL = Path.of(
			"src/main/resources/assets/hemomancy/models/item/hematic_stake.json");
	private static final Path STAKE_BLOCK_MODEL = Path.of(
			"src/main/resources/assets/hemomancy/models/block/hematic_stake.json");
	private static final Path LANG = Path.of("src/main/resources/assets/hemomancy/lang/en_us.json");

	@Test
	void faneHeartAndStakeAreWired() throws IOException {
		String stakeItemModel = Files.readString(STAKE_ITEM_MODEL).replace("\r\n", "\n");
		String stakeBlockModel = Files.readString(STAKE_BLOCK_MODEL).replace("\r\n", "\n");
		String lang = Files.readString(LANG).replace("\r\n", "\n");

		assertContains("stake item model routes to custom renderer", stakeItemModel, "\"parent\": \"builtin/entity\"");
		assertContains("stake block model no longer draws lightning-rod geometry", stakeBlockModel, "\"elements\": []");
		assertContains("adds hematic stake translation", lang, "\"block.hemomancy.hematic_stake\"");
		assertContains("adds bloodwell bloodline-gate translation", lang,
				"\"block.hemomancy.consecrated_bloodwell.not_bloodline\"");
	}

}

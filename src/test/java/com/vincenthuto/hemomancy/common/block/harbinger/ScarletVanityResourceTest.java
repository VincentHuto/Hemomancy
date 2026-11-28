package com.vincenthuto.hemomancy.common.block.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class ScarletVanityResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private ScarletVanityResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String blockstate = readResource("assets/hemomancy/blockstates/scarlet_vanity.json");
		String blockModel = readResource("assets/hemomancy/models/block/scarlet_vanity.json");
		String lootTable = readResource("data/hemomancy/loot_table/blocks/scarlet_vanity.json");
		String lang = readResource("assets/hemomancy/lang/en_us.json");

		assertContains("scarlet vanity blockstate should support north-facing rotation", blockstate,
				"\"facing=north,half=lower\"");
		assertContains("scarlet vanity static model should use the cutout block render path", blockModel,
				"\"render_type\": \"cutout\"");
		assertNotContains("scarlet vanity static model should not blend the room through the cabinet",
				blockModel, "\"render_type\": \"translucent\"");
		assertContains("scarlet vanity model should have a red cabinet face", blockModel,
				"\"name\": \"red_cabinet\"");
		assertContains("scarlet vanity model should have diamond trim like the reference vanity", blockModel,
				"\"name\": \"diamond_trim_left\"");
		assertContains("scarlet vanity model should have a raised back rail", blockModel,
				"\"name\": \"backsplash\"");
		assertContains("scarlet vanity should drop itself", lootTable,
				"\"name\": \"hemomancy:scarlet_vanity\"");
		assertContains("scarlet vanity should have a display name", lang,
				"\"block.hemomancy.scarlet_vanity\": \"Scarlet Vanity\"");
	}

	private static String readResource(String path) throws IOException {
		return read(RESOURCE_ROOT.resolve(path));
	}
}

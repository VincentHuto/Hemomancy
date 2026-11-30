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
				"\"render_type\": \"minecraft:cutout\"");
		assertNotContains("scarlet vanity static model should not blend the room through the cabinet",
				blockModel, "\"render_type\": \"minecraft:translucent\"");
		assertContains("scarlet vanity model should be painted on its own atlas", blockModel,
				"\"atlas\": \"hemomancy:block/scarlet_vanity\"");
		assertContains("scarlet vanity model should have its dressing counter", blockModel,
				"\"name\": \"Bloodwood counter\"");
		assertContains("scarlet vanity model should carry the mirror sill the frame stands on", blockModel,
				"\"name\": \"Mirror sill\"");
		assertNotContains("the glass is drawn by the renderer, never baked into the block", blockModel,
				"\"name\": \"Central pane glass\"");
		assertContains("scarlet vanity should drop itself", lootTable,
				"\"name\": \"hemomancy:scarlet_vanity\"");
		assertContains("scarlet vanity should have a display name", lang,
				"\"block.hemomancy.scarlet_vanity\": \"Scarlet Vanity\"");
	}

	private static String readResource(String path) throws IOException {
		return read(RESOURCE_ROOT.resolve(path));
	}
}

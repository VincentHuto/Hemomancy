package com.vincenthuto.hemomancy.common.block;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class HematicIronDoorWaterloggingTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private HematicIronDoorWaterloggingTest() {
	}

	@Test
	void allChecksPass() throws IOException {

		String blockstate = read(RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/hematic_iron_door.json"));
		assertContains("hematic iron door blockstate should ignore waterlogged states",
				blockstate, "\"multipart\"");
		assertNotContains("hematic iron door blockstate should not enumerate waterlogged variants",
				blockstate, "waterlogged=");
	}
}

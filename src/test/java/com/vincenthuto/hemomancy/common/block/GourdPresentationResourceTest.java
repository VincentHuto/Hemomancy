package com.vincenthuto.hemomancy.common.block;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class GourdPresentationResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private GourdPresentationResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String blockModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/gourd.json"));

		assertNotContains("gourd model should not inherit a full cube column", blockModel,
				"\"parent\": \"minecraft:block/cube_column\"");
		assertContains("gourd model has explicit element geometry", blockModel, "\"elements\"");
		assertContains("gourd model has the lower pod body", blockModel, "\"from\": [4, 0, 4]");
		assertContains("gourd model has the upper pod body", blockModel, "\"from\": [4, 7, 4]");
		assertContains("gourd model reaches its full ripe height", blockModel, "\"to\": [8.5, 14, 9.5]");
		assertContains("gourd model has a narrow stem nub", blockModel, "\"from\": [7.5, 13, 6.5]");

		for (int age = 0; age <= 7; age++) {
			assertContains("gourd stem stage " + age + " renders as transparent cutout",
					read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/gourd_stem_stage" + age + ".json")),
					"\"render_type\": \"cutout\"");
		}
		assertContains("attached gourd stem renders as transparent cutout",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/attached_gourd_stem.json")),
				"\"render_type\": \"cutout\"");
	}
}

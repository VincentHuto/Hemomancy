package com.vincenthuto.hemomancy.common.item.harbinger.tile;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

public final class SpecimenJarCaptureSourceTest {

	private SpecimenJarCaptureSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String tag = Files.readString(Path.of(
				"src/main/resources/data/hemomancy/tags/entity_type/specimen_jar_capturable.json"));
		assertContains("venom rib centipedes are capturable as specimens", tag, "\"hemomancy:venom_rib_centipede\"");
	}
}

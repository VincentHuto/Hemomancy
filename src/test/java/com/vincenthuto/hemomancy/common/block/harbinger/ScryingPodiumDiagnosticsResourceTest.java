package com.vincenthuto.hemomancy.common.block.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class ScryingPodiumDiagnosticsResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private ScryingPodiumDiagnosticsResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String lang = readResource("assets/hemomancy/lang/en_us.json");
		String reference = read(Path.of("docs/HEMOMANCY_REFERENCE.md"));

		assertContains("diagnostics menu should be localized", lang,
				"\"container.hemomancy.scrying_diagnostics\": \"Sanguine Diagnosis\"");
		assertContains("reference docs should describe the advanced diagnostic station", reference,
				"Advanced diagnostic station");
	}

	private static String readResource(String path) throws IOException {
		return read(RESOURCE_ROOT.resolve(path));
	}
}

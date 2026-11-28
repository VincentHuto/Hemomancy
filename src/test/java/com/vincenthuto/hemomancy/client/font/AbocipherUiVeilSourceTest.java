package com.vincenthuto.hemomancy.client.font;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class AbocipherUiVeilSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private AbocipherUiVeilSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {

		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));
		assertContains("ritual option translation", lang, "hemomancy.dialogue.vicar.option.open_blood_script");
		assertContains("ritual completion translation", lang, "hemomancy.dialogue.event.vicar_blood_shotting");
	}

}

package com.vincenthuto.hemomancy.client.screen.skilltree.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class ManipulationsDetailPanelSourceTest {

	private ManipulationsDetailPanelSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String language = read("src/main/resources/assets/hemomancy/lang/en_us.json");

		assertContains("language should include a description for Blood Shot",
				language, "\"hemomancy.manipulation.blood_shot.desc\"");
	}
}

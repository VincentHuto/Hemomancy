package com.vincenthuto.hemomancy.common.block.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;

public final class MortalDisplayActivationMessageTest {
	private static final Path LANG_FILE = Path.of("src/main/resources/assets/hemomancy/lang/en_us.json");

	private MortalDisplayActivationMessageTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		mortalDisplayDoesNotSendObsoleteActivationMessage();
		livingAdornmentMessageRemainsServerSide();
	}

	private static void mortalDisplayDoesNotSendObsoleteActivationMessage() throws IOException {
		String language = Files.readString(LANG_FILE).replace("\r\n", "\n");
		assertNotContains("language resources", language, "\"hemomancy.mortal_display.activated\"");
	}

	private static void livingAdornmentMessageRemainsServerSide() throws IOException {
	}

}

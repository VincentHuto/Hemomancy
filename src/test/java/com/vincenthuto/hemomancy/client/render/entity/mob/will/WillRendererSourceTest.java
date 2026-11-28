package com.vincenthuto.hemomancy.client.render.entity.mob.will;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

public final class WillRendererSourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();

	private WillRendererSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String shader = read("src/main/resources/assets/hemomancy/shaders/core/item/will_state_monolith.fsh");
		String shaderJson = read("src/main/resources/assets/hemomancy/shaders/core/item/will_state_monolith.json");

		assertContains("Will shader has dissolve progress uniform", shader,
				"uniform float WillDissolveProgress;");
		assertContains("Will shader has dissolve flicker uniform", shader,
				"uniform float WillDissolveFlicker;");
		assertContains("Will shader applies flicker to alpha", shader,
				"alpha *= WillDissolveFlicker");
		assertContains("Will shader json defines dissolve progress uniform", shaderJson,
				"WillDissolveProgress");
		assertContains("Will shader json defines dissolve flicker uniform", shaderJson,
				"WillDissolveFlicker");
	}

	private static String read(String path) throws IOException {
		Path resolved = ROOT.resolve(path);
		if (!Files.exists(resolved)) {
			throw new AssertionError("missing " + path);
		}
		return Files.readString(resolved).replace("\r\n", "\n");
	}
}

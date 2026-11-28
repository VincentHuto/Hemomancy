package com.vincenthuto.hemomancy.common.block;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class ScryingPodiumShaderResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private ScryingPodiumShaderResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String waterShader = read(RESOURCE_ROOT.resolve("assets/hemomancy/shaders/core/water.vsh"));
		String waterShaderJson = read(RESOURCE_ROOT.resolve("assets/hemomancy/shaders/core/water.json"));

		assertContains("water shader uses the vanilla camera model-view path",
				waterShader, "ProjMat * ModelViewMat * vec4(Position, 1.0)");
		assertNotContains("water shader does not use the old per-render custom modelview uniform",
				waterShader, "uniform mat4 modelview");
		assertNotContains("water shader json does not expose the old custom modelview uniform",
				waterShaderJson, "\"name\": \"modelview\"");
	}
}

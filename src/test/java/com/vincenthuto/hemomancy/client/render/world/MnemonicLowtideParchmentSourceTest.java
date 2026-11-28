package com.vincenthuto.hemomancy.client.render.world;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class MnemonicLowtideParchmentSourceTest {
	private static final Path REFERENCE = Path.of("docs/HEMOMANCY_REFERENCE.md");
	private static final Path PARCHMENT_ATLAS = Path.of(
			"src/main/resources/assets/hemomancy/textures/world/lowtide_parchment/parchment_atlas.png");
	private static final Path PARCHMENT_SHADER_JSON = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/mnemonic_lowtide_parchment.json");
	private static final Path PARCHMENT_VERTEX_SHADER = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/mnemonic_lowtide_parchment.vsh");
	private static final Path PARCHMENT_FRAGMENT_SHADER = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/mnemonic_lowtide_parchment.fsh");

	private MnemonicLowtideParchmentSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String reference = read(REFERENCE);

		assertContains("reference documents renderer-only floating parchment", reference,
				"floating torn parchment");
		assertContains("reference documents parchment is visual only", reference,
				"renderer-only");
		assertContains("reference documents parchment wind ripple", reference,
				"wind-rippling");
		assertFileExists("parchment texture atlas asset exists", PARCHMENT_ATLAS);
		assertFileExists("parchment shader json exists", PARCHMENT_SHADER_JSON);
		assertFileExists("parchment vertex shader exists", PARCHMENT_VERTEX_SHADER);
		assertFileExists("parchment fragment shader exists", PARCHMENT_FRAGMENT_SHADER);
		String parchmentShaderJson = read(PARCHMENT_SHADER_JSON);
		String parchmentVertexShader = read(PARCHMENT_VERTEX_SHADER);
		String parchmentFragmentShader = read(PARCHMENT_FRAGMENT_SHADER);
		assertContains("parchment shader json points to vertex shader", parchmentShaderJson,
				"hemomancy:world/mnemonic_lowtide_parchment");
		assertContains("parchment shader json samples parchment texture", parchmentShaderJson,
				"Sampler0");
		assertContains("parchment vertex shader uses wind strength", parchmentVertexShader,
				"WindRippleStrength");
		assertStartsWith("parchment vertex shader starts with a valid GLSL version directive", parchmentVertexShader,
				"#version 150");
		assertContains("parchment vertex shader normalizes the four-column atlas x coordinate", parchmentVertexShader,
				"pageUv = vec2(fract(UV0.x * 4.0), UV0.y)");
		assertNotContains("parchment vertex shader should not fold full-height atlas y into zero damping",
				parchmentVertexShader, "pageUv = fract(UV0 * 4.0)");
		assertContains("parchment vertex shader still samples the atlas uv", parchmentVertexShader,
				"texCoord0 = UV0;");
		assertNotContains("parchment vertex shader should not reference the removed uv variable", parchmentVertexShader,
				"texCoord0 = uv;");
		assertContains("parchment vertex shader ripples vertices", parchmentVertexShader,
				"rippleOffset");
		assertContains("parchment fragment shader samples atlas", parchmentFragmentShader,
				"texture(Sampler0");
	}

	private static void assertFileExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}

	private static void assertStartsWith(String label, String text, String expectedPrefix) {
		if (!text.startsWith(expectedPrefix)) {
			throw new AssertionError(label + ": expected prefix " + expectedPrefix);
		}
	}

}

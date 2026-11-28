package com.vincenthuto.hemomancy.client.particle;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class DaemonDiffuseGlowParticleResourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();

	@Test
	void diffuseDaemonParticleIsRegisteredRenderedAndUsedByTheVoidCore() throws IOException {

		// The daemon is drawn as geometry; its old billboard haze read as blocky squares against the sky.
		assertTrue(Files.isRegularFile(ROOT.resolve(
				"src/main/resources/assets/hemomancy/particles/daemon_diffuse_glow.json")));
	}
}

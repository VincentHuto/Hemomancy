package com.vincenthuto.hemomancy.common.entity.summon;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PuppeteerSummonVisualResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private PuppeteerSummonVisualResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		assertSummonVisuals("veinwing_vulture", "VeinwingVulture", "VexRenderer");
		assertSummonVisuals("marrow_spitter", "MarrowSpitter", "SkeletonRenderer");
		assertSummonVisuals("gorebound_hulk", "GoreboundHulk", "ZombieRenderer");
		assertSummonVisuals("scarlet_mummer", "ScarletMummer", "ZombieRenderer");

	}

	private static void assertSummonVisuals(String id, String className, String forbiddenRenderer) throws IOException {
		Path texturePath = RESOURCE_ROOT.resolve(
				"assets/hemomancy/textures/entity/puppeteer_summon/" + id + ".png");

		assertPng(className + " texture", texturePath);

	}

	private static void assertExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}

	private static void assertPng(String label, Path path) throws IOException {
		assertExists(label, path);
		byte[] bytes = Files.readAllBytes(path);
		byte[] pngHeader = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
		for (int i = 0; i < pngHeader.length; i++) {
			if (bytes.length <= i || bytes[i] != pngHeader[i]) {
				throw new AssertionError(label + ": not a PNG file " + path);
			}
		}
	}
}

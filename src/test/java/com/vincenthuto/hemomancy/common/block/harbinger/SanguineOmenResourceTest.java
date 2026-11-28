package com.vincenthuto.hemomancy.common.block.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class SanguineOmenResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private SanguineOmenResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String omenShaderJson = read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/shaders/core/screen/sanguine_omen_overlay.json"));
		String omenShader = read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/shaders/core/screen/sanguine_omen_overlay.fsh"));
		String screenShaderJson = read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/shaders/core/screen/sanguine_omen_screen_overlay.json"));
		String screenShader = read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/shaders/core/screen/sanguine_omen_screen_overlay.fsh"));
		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));
		String pickaxeMineable = read(RESOURCE_ROOT.resolve("data/minecraft/tags/block/mineable/pickaxe.json"));

		assertContains("shader json declares world sampler", omenShaderJson,
				"{ \"name\": \"Sampler0\" }");
		assertContains("fragment shader flips framebuffer y coordinates", omenShader,
				"vec2 baseUv = vec2(texCoord0.x, 1.0 - texCoord0.y);");
		assertContains("fragment shader samples the frame", omenShader,
				"texture(Sampler0, sampleUv)");
		assertContains("fragment shader uses a red and black scale", omenShader,
				"vec3 redScale = vec3(redValue, 0.0, 0.0);");
		assertContains("fragment shader crushes cloud-like pixels", omenShader,
				"float cloudMask");
		assertContains("fragment shader crushes water-like pixels", omenShader,
				"float waterMask");
		assertContains("fragment shader excludes warm terrain from cloud mask", omenShader,
				"float warmCloudExclusion");
		assertContains("fragment shader preserves warm terrain shadow texture", omenShader,
				"float warmTerrainMask");
		assertContains("fragment shader lifts warm terrain dark flecks", omenShader,
				"float shadowLift = 0.10 * warmTerrainMask * (1.0 - blackMask);");
		assertContains("screen shader json has no world sampler", screenShaderJson,
				"\"samplers\": []");
		assertContains("screen shader is procedural", screenShader,
				"float foam = smoothstep");
		assertExists("blockstate", RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/sanguine_omen.json"));
		assertExists("block model", RESOURCE_ROOT.resolve("assets/hemomancy/models/block/sanguine_omen.json"));
		assertExists("item model", RESOURCE_ROOT.resolve("assets/hemomancy/models/item/sanguine_omen.json"));
		assertExists("block texture", RESOURCE_ROOT.resolve("assets/hemomancy/textures/block/sanguine_omen.png"));
		assertExists("loot table", RESOURCE_ROOT.resolve("data/hemomancy/loot_table/blocks/sanguine_omen.json"));
		assertExists("overlay shader json",
				RESOURCE_ROOT.resolve("assets/hemomancy/shaders/core/screen/sanguine_omen_overlay.json"));
		assertExists("overlay fragment shader",
				RESOURCE_ROOT.resolve("assets/hemomancy/shaders/core/screen/sanguine_omen_overlay.fsh"));
		assertExists("screen overlay shader json",
				RESOURCE_ROOT.resolve("assets/hemomancy/shaders/core/screen/sanguine_omen_screen_overlay.json"));
		assertExists("screen overlay fragment shader",
				RESOURCE_ROOT.resolve("assets/hemomancy/shaders/core/screen/sanguine_omen_screen_overlay.fsh"));
		assertContains("display name is localized", lang,
				"\"block.hemomancy.sanguine_omen\": \"Sanguine Omen\"");
		assertContains("pickaxe mineable tag includes block", pickaxeMineable,
				"\"hemomancy:sanguine_omen\"");
	}

	private static void assertExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}
}

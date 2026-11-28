package com.vincenthuto.hemomancy.common.item;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class UnstainedWeaponRendererResourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();
	private static final String WEAPON_TEXTURES = "textures/entity/unstained_weapons/";

	@Test
	void unstainedWeaponRenderersAreWired() throws IOException {
		assertCustomRenderedItemModel("unstained_warhammer");
		assertCustomRenderedItemModel("silthmere_glaive");
		assertCustomRenderedItemModel("absolution_dagger");
		assertCustomRenderedItemModel("annettas_absolution_dagger");
		assertBbModelExport("UnstainedWarhammerModel", WEAPON_TEXTURES + "unstained_warhammer.png", true);
		assertBbModelExport("SilthmereGlaiveModel", WEAPON_TEXTURES + "silthmere_glaive.png", true);
		assertBbModelExport("AbsolutionDaggerModel", WEAPON_TEXTURES + "absolution_dagger.png", true);
		assertContains("src/main/resources/assets/hemomancy/models/item/bbmodel/SilthmereGlaiveModel.bbmodel",
				"-11.997736",
				"Glaive collar ribbon must invert Java Z rotation for Blockbench's flipped Y axis");
		for (String texture : new String[] { "unstained_warhammer", "silthmere_glaive", "absolution_dagger",
				"annettas_absolution_dagger" }) {
			assertPng("src/main/resources/assets/hemomancy/" + WEAPON_TEXTURES + texture + ".png");
			assertPng("src/main/resources/assets/hemomancy/" + WEAPON_TEXTURES + texture + "_glow.png");
		}
		assertPng("src/main/resources/assets/hemomancy/textures/item/unstained_shield.png");
		assertContains("src/main/resources/assets/hemomancy/models/item/unstained_shield.json", "lunar boss",
				"Unstained shield should keep its raised still-water moon boss");
		assertContains("src/main/resources/assets/hemomancy/models/item/unstained_shield.json", "verdigris boss ring",
				"Unstained shield should carry its patinated copper boss ring");

		assertContains("src/main/resources/assets/hemomancy/lang/en_us.json",
				"On hit: cripples enemies with Slowness and Weakness.",
				"Unstained warhammer should display weapon info like the glaive and dagger");

		for (String renderer : new String[] { "UnstainedWarhammerItemRenderer", "SilthmereGlaiveItemRenderer",
				"AbsolutionDaggerItemRenderer" }) {
		}
	}

	private static void assertCustomRenderedItemModel(String itemId) throws IOException {
		String json = read("src/main/resources/assets/hemomancy/models/item/" + itemId + ".json");
		assertTrue(json.contains("\"parent\"") && json.contains("\"builtin/entity\""),
				itemId + " must use builtin/entity so the custom item renderer is used");
		assertTrue(!json.contains("\"minecraft:item/handheld\"") && !json.contains("\"item/handheld\""),
				itemId + " must not regress to a flat handheld sprite model");
	}

	private static void assertBbModelExport(String modelName, String texturePath, boolean expectsRotation) throws IOException {
		String json = read("src/main/resources/assets/hemomancy/models/item/bbmodel/" + modelName + ".bbmodel");
		assertTrue(json.contains("\"model_format\": \"modded_entity\""),
				modelName + " must export as a Blockbench modded entity model");
		assertTrue(json.contains("\"box_uv\": true"),
				modelName + " must preserve box UVs for Java model parity");
		assertTrue(json.contains("\"elements\": ["),
				modelName + " must include exported cube elements");
		assertTrue(json.contains("\"relative_path\": \"../../../" + texturePath + "\""),
				modelName + " must point at its renderer texture");
		assertTrue(!expectsRotation || json.contains("\"rotation\": ["),
				modelName + " must preserve rotated Java PartPose groups");
	}

	private static void assertPng(String path) throws IOException {
		byte[] bytes = Files.readAllBytes(ROOT.resolve(path));
		assertTrue(bytes.length > 8 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G',
				path + " must be a PNG");
	}

	private static void assertContains(String path, String expected, String message) throws IOException {
		assertTrue(read(path).contains(expected), message + " (missing '" + expected + "')");
	}

	private static void assertTrue(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}

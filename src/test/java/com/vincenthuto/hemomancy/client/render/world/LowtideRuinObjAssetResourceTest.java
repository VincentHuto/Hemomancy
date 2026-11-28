package com.vincenthuto.hemomancy.client.render.world;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class LowtideRuinObjAssetResourceTest {
	private static final Path MODEL_ROOT = Path.of("src/main/resources/assets/hemomancy/models/world/lowtide_ruin");
	private static final Path OBJ_ROOT = MODEL_ROOT.resolve("obj");
	private static final Path TEXTURE_ROOT = Path.of("src/main/resources/assets/hemomancy/textures/world/lowtide_ruin");
	private static final Path BLOCK_ATLAS = Path.of("src/main/resources/assets/minecraft/atlases/blocks.json");
	private static final Path REFERENCE = Path.of("docs/HEMOMANCY_REFERENCE.md");
	private static final String[] PIECES = {
			"foundation_rubble",
			"tower_short",
			"arch_fragment",
			"dome_chapel",
			"spire_fragment"
	};
	private static final int[] PIECE_FACE_LIMITS = {
			1500,
			1250,
			900,
			1600,
			1000
	};

	private LowtideRuinObjAssetResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		for (int index = 0; index < PIECES.length; index++) {
			String piece = PIECES[index];
			assertModelJson(piece);
			assertObjSet(piece, PIECE_FACE_LIMITS[index]);
			assertTexture(piece);
		}
		assertTexture("tower_short_e");

		String towerMtl = read(OBJ_ROOT.resolve("tower_short.mtl"));
		assertContains("tower_short mat0 uses main texture", towerMtl, "map_Kd hemomancy:world/lowtide_ruin/tower_short");
		assertContains("tower_short mat1 uses emissive-source texture as normal diffuse art", towerMtl,
				"map_Kd hemomancy:world/lowtide_ruin/tower_short_e");
		assertNotContains("tower_short mtl should not keep converter placeholder diffuse", towerMtl, "Diffuse.png");
		assertNotContains("tower_short mtl should not keep converter placeholder entity diffuse", towerMtl,
				"EntityDiffuse.png");

		String reference = read(REFERENCE);
		String blockAtlas = read(BLOCK_ATLAS);

		assertContains("reference documents OBJ lowtide ruin field", reference,
				"OBJ-only flooded ruin field");
		assertContains("reference documents red dimming on lower OBJ ruin vertices", reference,
				"tweakable red dimming gradient baked into their lower OBJ vertices");
		assertContains("reference documents normal-based lighting on OBJ ruins", reference,
				"normal-based top and face lighting");
		assertContains("block atlas stitches lowtide OBJ texture directory", blockAtlas,
				"\"source\": \"world/lowtide_ruin\"");
		assertFileDoesNotExist("old unused tower broken OBJ should not stay in active asset set",
				OBJ_ROOT.resolve("tower_broken.obj"));
		assertFileDoesNotExist("old unused tower broken material should not stay in active asset set",
				OBJ_ROOT.resolve("tower_broken.mtl"));
	}

	private static void assertModelJson(String piece) throws IOException {
		Path path = MODEL_ROOT.resolve(piece + ".json");
		assertFileExists(piece + " model json", path);
		String json = read(path);
		assertContains(piece + " model json uses NeoForge default item parent", json,
				"\"parent\": \"neoforge:item/default\"");
		assertNotContains(piece + " model json should not use obsolete Forge default item parent", json,
				"\"parent\": \"forge:item/default\"");
		assertContains(piece + " model json uses NeoForge composite loader", json,
				"\"loader\": \"neoforge:composite\"");
		assertContains(piece + " model json uses NeoForge obj loader", json, "\"loader\": \"neoforge:obj\"");
		assertNotContains(piece + " model json should not use obsolete Forge loader namespace", json,
				"\"loader\": \"forge:");
		assertContains(piece + " model json disables automatic culling", json, "\"automatic_culling\": false");
		assertContains(piece + " model json flips v", json, "\"flip_v\": true");
		assertContains(piece + " model json is non-emissive", json, "\"emissive_ambient\": false");
		assertContains(piece + " model json points to obj", json,
				"\"model\": \"hemomancy:models/world/lowtide_ruin/obj/" + piece + ".obj\"");
	}

	private static void assertObjSet(String piece, int faceLimit) throws IOException {
		Path obj = OBJ_ROOT.resolve(piece + ".obj");
		Path mtl = OBJ_ROOT.resolve(piece + ".mtl");
		assertFileExists(piece + " obj", obj);
		assertFileExists(piece + " mtl", mtl);
		String objText = read(obj);
		String mtlText = read(mtl);
		assertContains(piece + " obj references normalized mtl", objText, "mtllib " + piece + ".mtl");
		assertAtMost(piece + " low-poly obj face count", countObjFaces(objText), faceLimit);
		assertContains(piece + " mtl uses Hemomancy texture path", mtlText,
				"map_Kd hemomancy:world/lowtide_ruin/" + piece);
		assertNotContains(piece + " mtl should not reference desktop/source file names", mtlText,
				"lowtide_ruin_" + piece + "_new.png");
		assertNotContains(piece + " mtl should not reference raw png paths", mtlText, ".png");
	}

	private static void assertTexture(String name) {
		assertFileExists(name + " texture", TEXTURE_ROOT.resolve(name + ".png"));
	}

	private static void assertFileExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}

	private static void assertFileDoesNotExist(String label, Path path) {
		if (Files.exists(path)) {
			throw new AssertionError(label + ": still exists " + path);
		}
	}

	private static int countObjFaces(String objText) {
		int count = 0;
		for (String line : objText.split("\n")) {
			if (line.startsWith("f ")) {
				count++;
			}
		}
		return count;
	}

	private static void assertAtMost(String label, int actual, int limit) {
		if (actual > limit) {
			throw new AssertionError(label + ": expected at most " + limit + " but got " + actual);
		}
	}
}

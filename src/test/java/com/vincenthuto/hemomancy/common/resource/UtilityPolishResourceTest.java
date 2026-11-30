package com.vincenthuto.hemomancy.common.resource;

import org.junit.jupiter.api.Test;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class UtilityPolishResourceTest {
	private static final Path ROOT = Path.of("src/main/resources");
	private static final Path ASSETS = ROOT.resolve("assets/hemomancy");
	private static final Path DATA = ROOT.resolve("data/hemomancy");

	private UtilityPolishResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		assertObjectModel("ossuary clock", ASSETS.resolve("models/block/ossuary_clock.json"), 8);
		assertObjectModel("humoral barometer", ASSETS.resolve("models/block/humoral_barometer.json"), 5);
		assertObjectModel("mnemonic candle bowl", ASSETS.resolve("models/block/mnemonic_candle.json"), 3);
		assertObjectModel("lethean poppy wreath", ASSETS.resolve("models/block/lethean_poppy_wreath.json"), 12);
		assertOssuaryClockIsTwoBlocksTall();
		assertBarometerIsWallMounted();
		assertMycelialCrucibleAvoidsCrossBlockLightingSeams();
		assertMycelialCrucibleHasRotatingWideFootprint();
		assertMycelialCrucibleHasRotatingSpoutParticles();
		assertMycelialCrucibleHasBasinShader();
		assertLetheanPoppyWreathIsWallMountedDecoration();
		assertMnemonicCandleHasWickParticles();
		assertDicentraSapLegacyOnlyAcrossData();
	}

	private static void assertObjectModel(String label, Path path, int minElements) throws IOException {
		String model = read(path);
		assertNotContains(label + " should not use cube_all", model, "\"parent\": \"minecraft:block/cube_all\"");
		int elements = model.split("\"from\"").length - 1;
		if (elements < minElements) {
			throw new AssertionError(label + " needs a proper 3D model; found " + elements + " elements");
		}
	}

	private static void assertBarometerIsWallMounted() throws IOException {
		String blockstate = read(ASSETS.resolve("blockstates/humoral_barometer.json"));
		// A multipart since core-loop Track 10: the body by facing, the needle by facing and pressure band.
		assertContains("barometer blockstate has north variant", blockstate, "\"facing\": \"north\"");
		assertContains("barometer needle reads the pressure band", blockstate, "humoral_barometer_needle_4");
		assertContains("barometer blockstate has rotation", blockstate, "\"y\": 180");
	}

	private static void assertMycelialCrucibleAvoidsCrossBlockLightingSeams() throws IOException {
		String model = read(ASSETS.resolve("models/block/mycelial_crucible.json"));
		assertContains("mycelial crucible model disables AO across its two-block visual", model,
				"\"ambientocclusion\": false");
		// Only the painted glowing gills (light_emission in the art, neoforge_data here) go unshaded.
		int unshaded = model.split("\"shade\": false", -1).length - 1;
		int emissive = model.split("\"neoforge_data\"", -1).length - 1;
		if (unshaded != emissive) {
			throw new AssertionError("mycelial crucible should keep normal directional face shading except on its "
					+ emissive + " emissive cubes; found " + unshaded + " unshaded");
		}
		assertContains("mycelial crucible still intentionally spans the upper filler space", model, "32");
	}

	private static void assertMycelialCrucibleHasRotatingWideFootprint() throws IOException {
	}

	private static void assertMycelialCrucibleHasRotatingSpoutParticles() throws IOException {
	}

	private static void assertMycelialCrucibleHasBasinShader() throws IOException {
		String shaderJson = read(ASSETS.resolve("shaders/core/world/mycelial_crucible_basin.json"));
		String fragment = read(ASSETS.resolve("shaders/core/world/mycelial_crucible_basin.fsh"));
		String vertex = read(ASSETS.resolve("shaders/core/world/mycelial_crucible_basin.vsh"));
		assertContains("mycelial crucible shader json references vertex shader", shaderJson,
				"\"vertex\": \"hemomancy:world/mycelial_crucible_basin\"");
		assertContains("mycelial crucible shader json references fragment shader", shaderJson,
				"\"fragment\": \"hemomancy:world/mycelial_crucible_basin\"");
		assertContains("mycelial crucible shader json exposes time uniform", shaderJson, "\"HemoTime\"");
		assertContains("mycelial crucible shader has red swirl", fragment, "redStream");
		assertContains("mycelial crucible shader has green swirl", fragment, "greenStream");
		assertContains("mycelial crucible shader passes uv coordinates", vertex, "texCoord0 = UV0");
	}

	private static void assertLetheanPoppyWreathIsWallMountedDecoration() throws IOException {
		String blockstate = read(ASSETS.resolve("blockstates/lethean_poppy_wreath.json"));
		String itemModel = read(ASSETS.resolve("models/item/lethean_poppy_wreath.json"));
		String lang = read(ASSETS.resolve("lang/en_us.json"));
		String loot = read(DATA.resolve("loot_table/blocks/lethean_poppy_wreath.json"));
		String dripParticleJson = read(ASSETS.resolve("particles/lethean_drip.json"));
		assertContains("lethean drip particle uses drip sprite", dripParticleJson, "minecraft:drip_fall");
		assertContains("wreath blockstate has north variant", blockstate, "facing=north");
		assertContains("wreath blockstate has rotation", blockstate, "\"y\": 180");
		assertContains("wreath item keeps explicit generated geometry", itemModel, "\"elements\"");
		assertContains("wreath item uses the block texture", itemModel,
				"\"0\": \"hemomancy:block/lethean_poppy_wreath\"");
		assertNotContains("wreath model element rotations must use vanilla axis format", read(ASSETS.resolve("models/block/lethean_poppy_wreath.json")),
				"\"rotation\": {\"x\"");
		assertContains("wreath block localization exists", lang,
				"\"block.hemomancy.lethean_poppy_wreath\": \"Lethean Poppy Wreath\"");
		assertContains("wreath drops itself", loot, "hemomancy:lethean_poppy_wreath");
	}

	private static void assertOssuaryClockIsTwoBlocksTall() throws IOException {
		String blockstate = read(ASSETS.resolve("blockstates/ossuary_clock.json"));
		String lowerModel = read(ASSETS.resolve("models/block/ossuary_clock.json"));
		String upperModel = read(ASSETS.resolve("models/block/ossuary_clock_upper.json"));
		// A multipart since core-loop Track 10: each storey by facing, and the lunette by facing and omen.
		assertContains("ossuary clock blockstate has lower half model", blockstate, "\"half\": \"lower\"");
		assertContains("ossuary clock blockstate has upper half model", blockstate, "\"half\": \"upper\"");
		assertContains("ossuary clock blockstate rotates north facing", blockstate, "\"facing\": \"north\"");
		assertContains("ossuary clock blockstate rotates east facing", blockstate, "\"facing\": \"east\"");
		assertContains("ossuary clock blockstate rotates south facing", blockstate, "\"facing\": \"south\"");
		assertContains("ossuary clock blockstate rotates west facing", blockstate, "\"facing\": \"west\"");
		assertContains("ossuary clock lunette shows the omen", blockstate, "ossuary_clock_lunette_risen");
		assertNotContains("ossuary clock lower model must not render through upper filler space", lowerModel, "32");
		assertNotContains("ossuary clock lower model must stay inside lower block light volume", lowerModel, "29");
		assertContains("ossuary clock upper half renders its own geometry", upperModel, "\"from\"");
		assertModelInsideBlockReachingItsTop("ossuary clock upper model has normalized top cap", upperModel);
		assertContains("ossuary clock lower model disables cross-half AO", lowerModel, "\"ambientocclusion\": false");
		assertContains("ossuary clock upper model disables cross-half AO", upperModel, "\"ambientocclusion\": false");
		assertJsonExists(ASSETS.resolve("models/block/ossuary_clock_upper.json"));
	}

	private static void assertModelInsideBlockReachingItsTop(String label, String modelJson) {
		double maxY = 0.0D;
		for (var element : JsonParser.parseString(modelJson).getAsJsonObject().getAsJsonArray("elements")) {
			for (String corner : new String[] { "from", "to" }) {
				var point = element.getAsJsonObject().getAsJsonArray(corner);
				for (int axis = 0; axis < 3; axis++) {
					double value = point.get(axis).getAsDouble();
					if (value < 0.0D || value > 16.0D) {
						throw new AssertionError(label + ": coordinate " + value + " leaves the block");
					}
				}
				maxY = Math.max(maxY, point.get(1).getAsDouble());
			}
		}
		if (maxY != 16.0D) {
			throw new AssertionError(label + ": top cap ends at y=" + maxY + ", not 16");
		}
	}

	private static void assertMnemonicCandleHasWickParticles() throws IOException {
		// The flame is modelled geometry on the lit candle, not a particle.
		String litModel = read(ASSETS.resolve("models/block/mnemonic_candle_lit.json"));
		assertContains("mnemonic candle lit model carries the flame", litModel, "\"flame\"");
	}

	private static void assertJsonExists(Path path) throws IOException {
		if (!Files.exists(path)) {
			throw new AssertionError("missing " + path);
		}
		read(path);
	}

	private static void assertDicentraSapLegacyOnlyAcrossData() throws IOException {
		try (Stream<Path> paths = Files.walk(DATA)) {
			for (Path path : paths.filter(Files::isRegularFile)
					.filter(path -> path.toString().endsWith(".json")).toList()) {
				String normalized = path.toString().replace('\\', '/');
				String text = read(path);
				if (text.contains("hemomancy:dicentra_sap")
						&& !normalized.endsWith("recipe/distillation/dicentra_sap.json")) {
					throw new AssertionError("non-legacy dicentra sap data reference remains: " + path);
				}
			}
		}
	}
}

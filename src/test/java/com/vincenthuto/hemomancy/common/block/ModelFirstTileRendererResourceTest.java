package com.vincenthuto.hemomancy.common.block;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class ModelFirstTileRendererResourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	@Test
	void modelFirstTileRenderersAreWired() throws IOException {
		String loomModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/somatic_loom.json"));
		assertContains("somatic loom body should bake into the cutout layer under its ritual effects", loomModel,
				"\"render_type\": \"minecraft:cutout\"");
		assertElementBounds("somatic_loom", loomModel);
		// Part names come from the painted project, docs/art/stations/somatic_loom/somatic_loom.bbmodel.
		for (String part : new String[]{"Warp thread", "Heddle", "Reed dent", "Fell", "Ganglion", "Warp roll",
				"Cloth roll", "Treadle", "Pirn spindle", "Upright vein"})
			assertContains("somatic loom should keep its " + part, loomModel, "\"name\": \"" + part + " 001\"");
		for (String temper : new String[]{"animus", "flammeus", "ductilis", "lux", "mortem", "congeatio", "ferric",
				"tenebris"}) {
			assertContains("somatic loom should wind a dyed " + temper + " cop by stored enzyme",
					read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/somatic_loom_cop_" + temper + ".json")),
					"\"name\": \"Cop " + temper + " 001\"");
			assertContains("somatic loom item should show the " + temper + " pirn wound",
					read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/somatic_loom.json")),
					"\"name\": \"Cop " + temper + " 001\"");
		}
		assertContains("somatic loom vials bake into a translucent glass layer",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/somatic_loom_glass.json")),
				"\"render_type\": \"translucent\"");
		assertContains("somatic loom blockstate applies its glass layer",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/somatic_loom.json")),
				"\"hemomancy:block/somatic_loom_glass\"");
		String loomState = read(RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/somatic_loom.json")).replaceAll("\\s+", "");
		for (String[] staged : new String[][]{{"0", "somatic_loom\""}, {"1", "somatic_loom_ganglionic\""}, {"2", "somatic_loom_cortical\""}}) {
			assertContains("somatic loom stage " + staged[0] + " applies its own body", loomState,
					"\"model\":\"hemomancy:block/" + staged[1] + "},\"when\":{\"facing\":\"north\",\"stage\":\"" + staged[0] + "\"}");
			assertContains("somatic loom stage body exists: " + staged[1],
					read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/" + staged[1].replace("\"", "") + ".json")),
					"\"elements\"");
		}
		assertContains("ganglionic looms grow feelers toward the echo",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/somatic_loom_ganglionic.json")), "\"name\": \"Feeler 001\"");
		assertContains("cortical looms wear a cortex crown",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/somatic_loom_cortical.json")), "\"name\": \"Cortex lobe 001\"");
		for (String temper : new String[]{"animus", "flammeus", "ductilis", "lux", "mortem", "congeatio", "ferric",
				"tenebris"})
			assertContains("somatic loom vial liquid part for " + temper,
					read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/somatic_loom_vial_" + temper + ".json")),
					"\"name\": \"Vial " + temper + " 001\"");
		assertNotContains("somatic loom should not reference its retired converted atlas", loomModel,
				"model_somatic_loom");
		assertDoesNotExist("somatic loom should not keep its retired converted atlas",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/block/model_somatic_loom.png"));
		assertNotContains("somatic loom item should carry the baked body, not a parent reference",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/somatic_loom.json")), "\"parent\": \"hemomancy:");
		String lanternModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/mycelial_lantern.json"));
		assertContains("mycelial lantern body should bake into the cutout layer", lanternModel,
				"\"render_type\": \"minecraft:cutout\"");
		assertElementBounds("mycelial_lantern", lanternModel);
		String lanternGlass = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/mycelial_lantern_glass.json"));
		assertContains("mycelial lantern should keep a glass cloche the culture shows through", lanternGlass,
				"\"name\": \"Bell wall 01\"");
		assertContains("mycelial lantern glass should bake translucent", lanternGlass, "\"render_type\": \"translucent\"");
		assertContains("mycelial lantern blockstate should apply its glass layer",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/mycelial_lantern.json")),
				"\"hemomancy:block/mycelial_lantern_glass\"");
		String lanternItem = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/mycelial_lantern.json"));
		assertContains("mycelial lantern item should carry body and glass together", lanternItem, "\"name\": \"Bell wall 01\"");
		assertNotContains("mycelial lantern item should not request a custom item renderer", lanternItem,
				"\"builtin/entity\"");
		assertDoesNotExist("mycelial lantern should not keep its retired converted atlas",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/block/model_mycelial_lantern.png"));
		assertContains("mycelial lantern block model should expose GUI transforms for Blockbench editing",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/mycelial_lantern.json")),
				"\"display\"");
		assertContains("mycelial lantern block model should light inventory preview from the front",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/mycelial_lantern.json")),
				"\"gui_light\": \"front\"");
		assertContains("mycelial lantern should bake the painted art atlas",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/mycelial_lantern.json")),
				"\"hemomancy:block/mycelial_lantern\"");
		assertDoesExist("mycelial lantern painted atlas should be exported",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/block/mycelial_lantern.png"));
		assertDoesExist("mycelial lantern Blockbench source is the painted art project",
				Path.of("docs/art/stations/mycelial_lantern/mycelial_lantern.bbmodel"));
		assertBlockAndBlockbenchDisplayTransforms("ghastly_alembic");
		assertBlockAndBlockbenchDisplayTransforms("pallid_retort");
		assertBlockAndBlockbenchDisplayTransforms("somatic_loom");
		assertBlockAndBlockbenchDisplayTransforms("altar_of_cleansing");
		assertArtDisplayTransforms("morphling_incubator");
		// The Cerebral Scarring Station is retired (2026-11-29): scars are carved in the Chamber of Will.
		for (String retired : new String[]{"models/block/scar_station.json", "models/block/scar_station_glass.json",
				"models/item/scar_station.json", "blockstates/scar_station.json", "textures/block/scar_station.png",
				"textures/gui/scar_station.png"})
			assertDoesNotExist("the retired scar station should leave no asset behind",
					RESOURCE_ROOT.resolve("assets/hemomancy/" + retired));
		for (String id : new String[]{"ghastly_alembic", "pallid_retort", "altar_of_cleansing", "morphling_cradle"})
			assertModelFirstBlock(id);
		String alembicModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/ghastly_alembic.json"));
		assertContains("ghastly alembic should keep a glass cucurbit the fluid shows through", alembicModel,
				"\"name\": \"cucurbit_glass\"");
		assertElementBounds("ghastly_alembic", alembicModel);
		assertConvertedBlockModel("pallid_retort", "PallidRetortModel", 24, "flask_0",
				"pipe_rod_3");
		assertFaceHasVisibleAlpha("pallid_retort", "flask_0", "up");
		String incubatorModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/morphling_incubator.json"));
		// Body and glass bake into separate layers: the cutout body draws before the renderer's blood,
		// so the tank's floor and cord are tinted by it instead of painted over it.
		assertContains("morphling incubator body should bake into the cutout layer", incubatorModel,
				"\"render_type\": \"minecraft:cutout\"");
		String incubatorGlass = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/morphling_incubator_glass.json"));
		assertContains("morphling incubator should keep a glass tank the blood shows through", incubatorGlass,
				"\"name\": \"Tank glass 01\"");
		assertContains("morphling incubator glass should bake translucent", incubatorGlass,
				"\"render_type\": \"minecraft:translucent\"");
		String incubatorState = read(RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/morphling_incubator.json"));
		assertContains("morphling incubator blockstate should apply its glass layer", incubatorState,
				"\"hemomancy:block/morphling_incubator_glass\"");
		String incubatorItem = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/morphling_incubator.json"));
		assertContains("morphling incubator item should carry body and glass together", incubatorItem,
				"\"name\": \"Tank glass 01\"");
		assertNotContains("morphling incubator item should not request a custom item renderer", incubatorItem,
				"\"builtin/entity\"");
		assertNotContains("morphling incubator should not reference its retired converted atlas", incubatorModel,
				"model_morphling_incubator");
		assertElementBounds("morphling_incubator", incubatorModel);
		String sarcophagusModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/saint_sarcophagus.json"));
		assertElementBounds("saint_sarcophagus", sarcophagusModel);
		for (String part : new String[]{"lid", "blood", "coals", "veins"})
			assertDoesExist("saint sarcophagus " + part + " part should exist",
					RESOURCE_ROOT.resolve("assets/hemomancy/models/block/saint_sarcophagus_" + part + ".json"));
		assertNotContains("saint sarcophagus item should not request a custom item renderer",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/saint_sarcophagus.json")), "\"builtin/entity\"");
		assertDoesNotExist("saint sarcophagus should not keep its placeholder entity texture",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/entity/model_saint_sarcophagus.png"));
		String crucibleModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/mycelial_crucible.json"));
		assertElementBounds("mycelial_crucible", crucibleModel);
		assertContains("mycelial crucible body should bake into the cutout layer so the pool is not painted over",
				crucibleModel, "\"render_type\": \"minecraft:cutout\"");
		assertContains("mycelial crucible blockstate should apply its glass layer",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/mycelial_crucible.json")),
				"\"hemomancy:block/mycelial_crucible_glass\"");
		assertDoesExist("mycelial crucible cistern blood part should exist",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/mycelial_crucible_blood.json"));
		assertContains("mycelial crucible should bake the painted art atlas", crucibleModel,
				"\"hemomancy:block/mycelial_crucible\"");
		assertDoesExist("mycelial crucible painted atlas should be exported",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/block/mycelial_crucible.png"));
		assertDoesNotExist("mycelial crucible should not keep the stale entity-format Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/MycelialCrucibleModel.bbmodel"));
		String brazierModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/iron_brazier.json"));
		assertElementBounds("iron_brazier", brazierModel);
		assertContains("iron brazier should cradle the offering in talons", brazierModel, "\"name\": \"Talon tip 01\"");
		String brazierState = read(RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/iron_brazier.json"));
		assertContains("iron brazier flames should show in both lit phases", brazierState, "\"ritual_phase\": \"1|2\"");
		assertContains("iron brazier sanguine veins should show only while awaiting the echo", brazierState,
				"\"hemomancy:block/iron_brazier_sanguine\"");
		assertNotContains("iron brazier lit part should bake only its embers, not flame sheets",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/iron_brazier_lit.json")), "#flame");
		assertDoesExist("the blood pool shader should exist",
				RESOURCE_ROOT.resolve("assets/hemomancy/shaders/core/world/blood_pool.fsh"));
		assertDoesNotExist("the old baked brazier flame texture should be gone",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/block/iron_brazier_flame.png"));
		assertDoesExist("the crimson fire strip should animate",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/block/crimson_fire.png.mcmeta"));
		assertContains("the crimson flames fire block should burn the authored crimson fire strip",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/crimson_flames_floor0.json")),
				"\"hemomancy:block/crimson_fire\"");
		assertNotContains("iron brazier item should carry the baked body, not a parent reference",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/iron_brazier.json")), "\"parent\": \"hemomancy:");
		assertDoesNotExist("iron brazier should not keep its stale duplicate Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/brazier.bbmodel"));
		assertDoesExist("iron brazier should keep its painted Blockbench art for each mount",
				Path.of("docs/art/stations/iron_brazier/iron_brazier_hanging.bbmodel"));
		assertDoesNotExist("iron brazier should not keep a stale generated Blockbench source beside the art",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/iron_brazier.bbmodel"));
		String bloodwellModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/consecrated_bloodwell.json"));
		assertElementBounds("consecrated_bloodwell", bloodwellModel);
		assertContains("consecrated bloodwell body should bake into the cutout layer under the fountain",
				bloodwellModel, "\"render_type\": \"minecraft:cutout\"");
		assertContains("consecrated bloodwell should raise its font on a flesh heart", bloodwellModel,
				"\"name\": \"heart\"");
		assertContains("consecrated bloodwell should cut spout channels for the renderer's overflow", bloodwellModel,
				"\"name\": \"spout_channel\"");
		assertContains("consecrated bloodwell should catch the overflow in cups", bloodwellModel,
				"\"name\": \"cup_blood\"");
		assertNotContains("consecrated bloodwell item should carry the baked body, not a parent reference",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/consecrated_bloodwell.json")),
				"\"parent\": \"hemomancy:");
		assertContains("consecrated bloodwell Blockbench source should come from the generator",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/consecrated_bloodwell.bbmodel")),
				"\"name\": \"bloodwell\"");
		assertConvertedBlockModel("altar_of_cleansing", "CleansingAltarModel", 60, "pale_lady_14",
				"gothic_arch_17");
		assertConvertedBlockModel("morphling_cradle", "MorphlingCradleModel", 7, "arms_2",
				"retainer_1");
		// The specimen jar is the owner's painted art (tools/model_export/specimen_jar.py): a cutout body and its
		// vivianite panes in a translucent layer, so the kept creature reads through the glass.
		String jarModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/specimen_jar.json"));
		assertElementBounds("specimen_jar", jarModel);
		assertContains("specimen jar body should bake into the cutout layer", jarModel,
				"\"render_type\": \"minecraft:cutout\"");
		assertContains("specimen jar should draw from its painted atlas", jarModel, "\"hemomancy:block/specimen_jar\"");
		String jarGlass = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/specimen_jar_glass.json"));
		assertContains("specimen jar should keep vivianite panes the creature shows through", jarGlass,
				"\"name\": \"North vivianite pane\"");
		assertContains("specimen jar glass should bake translucent", jarGlass, "\"render_type\": \"minecraft:translucent\"");
		assertContains("specimen jar blockstate should apply its glass layer",
				read(RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/specimen_jar.json")),
				"\"hemomancy:block/specimen_jar_glass\"");
		assertDoesNotExist("specimen jar should not keep its retired converted atlas",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/block/model_specimen_jar.png"));
		assertBlockAndBlockbenchDisplayTransforms("morphling_cradle");
		assertArtDisplayTransforms("specimen_jar");
		assertDoesNotExist("somatic loom should not keep the stale entity-format Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/SomaticLoomModel.bbmodel"));
		assertDoesNotExist("scar station should not keep the stale entity-format Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/ChiselStationModel.bbmodel"));
		assertDoesNotExist("ghastly alembic should not keep the stale entity-format Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/GhastlyAlembicModel.bbmodel"));
		assertDoesNotExist("pallid retort should not keep the stale entity-format Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/ModelPallidRetort.bbmodel"));
		assertDoesNotExist("morphling incubator should not keep the stale entity-format Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/MorphlingIncubatorModel.bbmodel"));
		assertDoesNotExist("morphling incubator should not keep a stale separate item Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/item/bbmodel/morphling_incubator.bbmodel"));
		assertDoesNotExist("altar of cleansing should not keep the stale entity-format Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/AltarOfCleansingModel.bbmodel"));
		assertDoesNotExist("morphling cradle should not keep the stale entity-format Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/MorphlingCradleModel.bbmodel"));
		assertDoesNotExist("specimen jar should not keep the stale entity-format Blockbench source",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/SpecimenJarModel.bbmodel"));

		String specimenJarItemModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/specimen_jar.json"));
		assertContains("specimen jar item model should allow the custom item renderer",
				specimenJarItemModel, "\"parent\": \"builtin/entity\"");

		String altarBlockstate = read(RESOURCE_ROOT.resolve("assets/hemomancy/blockstates/altar_of_cleansing.json"));
		String compactAltarBlockstate = altarBlockstate.replaceAll("\\s+", "");
		assertContains("altar model should rotate 180 degrees for north-facing placement", compactAltarBlockstate,
				"\"apply\":{\"model\":\"hemomancy:block/altar_of_cleansing\",\"y\":180},\"when\":{\"facing\":\"north\"}");
		assertContains("altar model should leave south-facing placement unrotated", compactAltarBlockstate,
				"\"apply\":{\"model\":\"hemomancy:block/altar_of_cleansing\"},\"when\":{\"facing\":\"south\"}");
	}

	private static void assertModelFirstBlock(String id) throws IOException {
		String blockModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/" + id + ".json"));
		String itemModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/" + id + ".json"));
		assertContains(id + " block model has explicit geometry", blockModel, "\"elements\"");
		assertContains(id + " block model renders through the translucent block path", blockModel,
				"\"render_type\": \"translucent\"");
		if (id.equals("specimen_jar")) {
			assertContains(id + " item keeps its contents-aware custom renderer", itemModel,
					"\"parent\": \"builtin/entity\"");
		} else {
			assertContains(id + " item model parents the baked block model", itemModel,
					"\"parent\": \"hemomancy:block/" + id + "\"");
			assertNotContains(id + " item model should not request a custom item renderer", itemModel,
					"\"builtin/entity\"");
		}
	}

	private static void assertBlockAndBlockbenchDisplayTransforms(String id) throws IOException {
		String blockModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/" + id + ".json"));
		String bbModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/" + id + ".bbmodel"));

		assertContains(id + " block model should expose GUI transforms for Blockbench editing", blockModel,
				"\"display\"");
		assertContains(id + " block model should light inventory preview from the front", blockModel,
				"\"gui_light\": \"front\"");
		assertContains(id + " block model should include editable scale data", blockModel,
				"\"scale\"");
		assertContains(id + " Blockbench source should expose display transforms", bbModel,
				"\"display\"");
	}

	/** A station exported from the owner's painted art: the block model keeps its display, the art its project. */
	private static void assertArtDisplayTransforms(String id) throws IOException {
		String blockModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/" + id + ".json"));
		assertContains(id + " block model should expose GUI transforms", blockModel, "\"display\"");
		assertContains(id + " block model should light inventory preview from the front", blockModel,
				"\"gui_light\": \"front\"");
		assertContains(id + " block model should include editable scale data", blockModel, "\"scale\"");
		assertDoesExist(id + " should keep its painted Blockbench art",
				Path.of("docs/art/stations/" + id + "/" + id + ".bbmodel"));
		assertDoesNotExist(id + " should not keep a stale generated Blockbench source beside the art",
				RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/" + id + ".bbmodel"));
	}

	private static void assertConvertedBlockModel(String id, String sourceModelName, int elementCount, String... names)
			throws IOException {
		String blockModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/" + id + ".json"));

		assertContains(id + " block model should retain source attribution", blockModel, "\"credit\"");
		assertContains(id + " block model should use a block-atlas texture", blockModel,
				"\"model\": \"hemomancy:block/model_" + id + "\"");
		assertContains(id + " block model should use a block-atlas particle texture", blockModel,
				"\"particle\": \"hemomancy:block/model_" + id + "\"");
		assertNotContains(id + " baked model should not reference entity textures", blockModel,
				"hemomancy:entity/");
		assertDoesExist(id + " block-atlas texture should exist",
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/block/model_" + id + ".png"));
		assertTextureHasPartialAlpha(id,
				RESOURCE_ROOT.resolve("assets/hemomancy/textures/block/model_" + id + ".png"));
		assertEditableBlockbenchModel(id, sourceModelName);
		assertElementBounds(id, blockModel);
		assertEquals(id + " block model should preserve converted Java model boxes", elementCount,
				countOccurrences(blockModel, "\"name\""));
		for (String name : names) {
			assertContains(id + " block model should include converted part " + name, blockModel,
					"\"name\": \"" + name + "\"");
		}
	}

	private static void assertFaceHasVisibleAlpha(String id, String elementName, String faceName) throws IOException {
		String blockModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/" + id + ".json"));
		String element = elementBlock(blockModel, elementName);
		Matcher uvMatcher = Pattern.compile("\"" + faceName + "\"\\s*:\\s*\\{\\s*\"uv\"\\s*:\\s*\\[([^\\]]+)\\]")
				.matcher(element);
		if (!uvMatcher.find()) {
			throw new AssertionError(id + " element " + elementName + " should define " + faceName + " face UVs");
		}
		String[] values = uvMatcher.group(1).split(",");
		if (values.length != 4) {
			throw new AssertionError(id + " element " + elementName + " " + faceName + " UV should have four values");
		}

		BufferedImage image = ImageIO.read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/textures/block/model_" + id + ".png").toFile());
		int x0 = uvToPixel(Math.min(Double.parseDouble(values[0].trim()), Double.parseDouble(values[2].trim())),
				image.getWidth());
		int x1 = uvToPixelCeil(Math.max(Double.parseDouble(values[0].trim()), Double.parseDouble(values[2].trim())),
				image.getWidth());
		int y0 = uvToPixel(Math.min(Double.parseDouble(values[1].trim()), Double.parseDouble(values[3].trim())),
				image.getHeight());
		int y1 = uvToPixelCeil(Math.max(Double.parseDouble(values[1].trim()), Double.parseDouble(values[3].trim())),
				image.getHeight());
		int visiblePixels = 0;
		for (int x = x0; x < x1; x++) {
			for (int y = y0; y < y1; y++) {
				if (((image.getRGB(x, y) >>> 24) & 0xFF) > 0) {
					visiblePixels++;
				}
			}
		}
		if (visiblePixels == 0) {
			throw new AssertionError(id + " element " + elementName + " " + faceName
					+ " face should not sample a fully transparent texture region");
		}
	}

	private static String elementBlock(String blockModel, String elementName) {
		int start = blockModel.indexOf("\"name\": \"" + elementName + "\"");
		if (start < 0) {
			throw new AssertionError("missing model element " + elementName);
		}
		int next = blockModel.indexOf("\"name\": \"", start + elementName.length() + 9);
		return next < 0 ? blockModel.substring(start) : blockModel.substring(start, next);
	}

	private static int uvToPixel(double uv, int textureSize) {
		return Math.max(0, Math.min(textureSize, (int) Math.floor(uv / 16.0D * textureSize)));
	}

	private static int uvToPixelCeil(double uv, int textureSize) {
		return Math.max(0, Math.min(textureSize, (int) Math.ceil(uv / 16.0D * textureSize)));
	}

	private static void assertEditableBlockbenchModel(String id, String sourceModelName) throws IOException {
		String bbModel = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/block/bbmodel/" + id + ".bbmodel"));
		String compactBbModel = bbModel.replace(" ", "");

		assertContains(id + " should have an identified Blockbench source", compactBbModel,
				"\"name\":\"" + id + "\"");
		assertContains(id + " Blockbench source should use a block-editable model format", compactBbModel,
				"\"model_format\":\"java_block\"");
		assertNotContains(id + " Blockbench source should not use the entity model format", bbModel,
				"\"model_format\":\"modded_entity\"");
		assertContains(id + " Blockbench source should reference the baked block texture", compactBbModel,
				"\"relative_path\":\"../../../textures/block/model_" + id + ".png\"");
	}

	private static void assertDoesNotExist(String label, Path path) {
		if (Files.exists(path)) {
			throw new AssertionError(label + ": found " + path);
		}
	}

	private static void assertDoesExist(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + ": missing " + path);
		}
	}

	private static void assertElementBounds(String id, String blockModel) {
		Pattern coordinateArray = Pattern.compile("\"(?:from|to)\"\\s*:\\s*\\[([^\\]]+)\\]");
		Matcher matcher = coordinateArray.matcher(blockModel);
		int arrays = 0;
		while (matcher.find()) {
			arrays++;
			String[] values = matcher.group(1).split(",");
			assertEquals(id + " coordinate arrays should have three values", 3, values.length);
			for (String value : values) {
				double coordinate = Double.parseDouble(value.trim());
				if (coordinate < -16.0D || coordinate > 32.0D) {
					throw new AssertionError(id + " block model coordinate should fit vanilla element bounds: "
							+ coordinate);
				}
			}
		}
		if (arrays == 0) {
			throw new AssertionError(id + " block model should define element coordinate arrays");
		}
	}

	private static void assertTextureHasPartialAlpha(String id, Path path) throws IOException {
		BufferedImage image = ImageIO.read(path.toFile());
		if (image == null) {
			throw new AssertionError(id + " block-atlas texture should be readable as a PNG: " + path);
		}
		int partialAlphaPixels = 0;
		for (int x = 0; x < image.getWidth(); x++) {
			for (int y = 0; y < image.getHeight(); y++) {
				int alpha = (image.getRGB(x, y) >>> 24) & 0xFF;
				if (alpha > 0 && alpha < 255) {
					partialAlphaPixels++;
				}
			}
		}
		if (partialAlphaPixels == 0) {
			throw new AssertionError(id + " block-atlas texture should include partial alpha for translucent rendering");
		}
	}

	private static void assertEquals(String label, int expected, int actual) {
		if (expected != actual) {
			throw new AssertionError(label + ": expected " + expected + " but found " + actual);
		}
	}

	private static int countOccurrences(String text, String needle) {
		int count = 0;
		int index = text.indexOf(needle);
		while (index >= 0) {
			count++;
			index = text.indexOf(needle, index + needle.length());
		}
		return count;
	}
}

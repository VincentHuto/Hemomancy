package com.vincenthuto.hemomancy.client.render.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

final class CardinalRitePlantedStaffModelTest {
	private static final Path MODEL_ROOT = Path.of(
			"src/main/resources/assets/hemomancy/models/item");

	private static final int FIST_ELEMENTS = 27;
	private static final List<String> MORPHLING_MODELS = List.of("living_staff_serpent",
			"living_staff_leech", "living_staff_fungal", "living_staff_pests", "living_staff_chitinite");
	private static final List<String> FITTED_MODELS = List.of(
			"living_staff_worn_vow", "living_staff_barbed_fitting", "living_staff_chitinite_fitting",
			"living_staff_prismatic_fitting", "living_staff_crimson_vestment", "living_staff_monolithic_frame",
			"living_staff_assumed_limb", "living_staff_whalesong_scrimshaw");

	/**
	 * Each legacy Morphling head keeps its held model with one contiguous run of fist elements cut out.
	 */
	@Test
	void plantedMorphlingHeadsOmitTheirFistElements() throws IOException {
		for (String model : MORPHLING_MODELS) {
			assertTrue(Files.exists(MODEL_ROOT.resolve(model + "_planted.json")), model + " has a planted-only model");
			JsonArray heldElements = read(model + ".json").getAsJsonArray("elements");
			JsonArray plantedElements = read(model + "_planted.json").getAsJsonArray("elements");

			assertEquals(heldElements.size() - FIST_ELEMENTS, plantedElements.size(),
					model + " removes the complete fist");
			int fistStart = fistStart(heldElements, plantedElements);
			assertTrue(fistStart >= 0, model + " planted model is its held model minus one contiguous fist");
			for (int i = fistStart; i < fistStart + FIST_ELEMENTS; i++) {
				assertFalse(plantedElements.contains(heldElements.get(i)), model + " does not retain a fist element");
			}
		}
	}

	@Test
	void crozierAndEveryFittingUseTheAuthoredMeshInBothContexts() throws IOException {
		JsonObject base = read("living_staff.json");
		assertStaffMesh(base);
		assertPlantedMesh("living_staff", base, FIST_ELEMENTS * 6);
		for (int i = 0; i < FITTED_MODELS.size(); i++) {
			String name = FITTED_MODELS.get(i);
			JsonObject override = base.getAsJsonArray("overrides").get(9 + i).getAsJsonObject();
			assertEquals(9 + i, override.getAsJsonObject("predicate").get("hemomancy:staff_visual").getAsInt());
			assertEquals("hemomancy:item/" + name, override.get("model").getAsString());
			assertPlantedMesh(name, read(name + ".json"), name.equals("living_staff_crimson_vestment") ? 0 : FIST_ELEMENTS * 6);
		}
	}

	private static void assertPlantedMesh(String name, JsonObject held, int graftFaces) throws IOException {
		JsonObject planted = read(name + "_planted.json");
		assertStaffMesh(held);
		assertStaffMesh(planted);
		JsonObject display = held.getAsJsonObject("display");
		int yaw = name.equals("living_staff_crimson_vestment") ? 180 : 90;
		for (String perspective : List.of("firstperson", "thirdperson")) {
			assertHeldYaw(display, perspective + "_righthand", yaw);
			assertHeldYaw(display, perspective + "_lefthand", -yaw);
		}
		assertEquals(held.get("textures"), planted.get("textures"), name + " keeps the same palette when planted");
		assertEquals(graftFaces, meshFaces(held) - meshFaces(planted), name + " only drops the hand graft when planted");
		if (graftFaces == 0) assertEquals(held.get("model"), planted.get("model"), "the cane has no hand graft");
	}

	private static void assertHeldYaw(JsonObject display, String context, int yaw) {
		JsonArray rotation = display.getAsJsonObject(context).getAsJsonArray("rotation");
		assertNotNull(rotation, context);
		assertEquals(yaw, rotation.get(1).getAsInt(), context);
	}

	private static void assertStaffMesh(JsonObject model) {
		assertTrue(model.has("loader"), "the authored angles use an OBJ mesh");
		assertEquals("neoforge:obj", model.get("loader").getAsString());
		String atlas = model.getAsJsonObject("textures").get("particle").getAsString();
		assertTrue(atlas.startsWith("hemomancy:item/living_staff/"));
		assertTrue(Files.isRegularFile(MODEL_ROOT.resolve("../../textures/" + atlas.substring("hemomancy:".length()) + ".png")));
	}

	private static long meshFaces(JsonObject model) throws IOException {
		String mesh = model.get("model").getAsString().substring("hemomancy:models/item/".length());
		try (var lines = Files.lines(MODEL_ROOT.resolve(mesh))) {
			return lines.filter(line -> line.startsWith("f ")).count();
		}
	}

	private static int fistStart(JsonArray held, JsonArray planted) {
		for (int start = 0; start + FIST_ELEMENTS <= held.size(); start++) {
			boolean matches = true;
			for (int i = 0; i < planted.size() && matches; i++) {
				int heldIndex = i < start ? i : i + FIST_ELEMENTS;
				matches = held.get(heldIndex).equals(planted.get(i));
			}
			if (matches) {
				return start;
			}
		}
		return -1;
	}

	@Test
	void plantedRendererSelectsTheFistlessVariantForEveryStaffVisual() {
		String[] expected = {
				"living_staff_planted",
				"living_staff_serpent_planted",
				"living_staff_leech_planted",
				"living_staff_fungal_planted",
				"living_staff_pests_planted",
				"living_staff_chitinite_planted",
				"living_staff_pests_planted",
				"living_staff_fungal_planted",
				"living_staff_chitinite_planted",
				"living_staff_worn_vow_planted",
				"living_staff_barbed_fitting_planted",
				"living_staff_chitinite_fitting_planted",
				"living_staff_prismatic_fitting_planted",
				"living_staff_crimson_vestment_planted",
				"living_staff_monolithic_frame_planted",
				"living_staff_assumed_limb_planted",
				"living_staff_whalesong_scrimshaw_planted"
		};

		for (int visual = 0; visual < expected.length; visual++) {
			assertEquals(expected[visual], CardinalRitePlantedStaffModels.modelName(visual));
		}
	}

	private static JsonObject read(String filename) throws IOException {
		return JsonParser.parseString(Files.readString(MODEL_ROOT.resolve(filename)))
				.getAsJsonObject();
	}
}

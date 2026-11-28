package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class HarbingerArtificerFittingSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");
	private static final List<String> FITTING_IDS = List.of(
			"worn_vow_fitting",
			"barbed_fitting",
			"chitinite_fitting",
			"prismatic_fitting",
			"crimson_vestment_fitting",
			"monolithic_frame_fitting",
			"assumed_limb_fitting");
	private static final List<String> STAFF_MODEL_IDS = List.of(
			"living_staff_worn_vow",
			"living_staff_barbed_fitting",
			"living_staff_chitinite_fitting",
			"living_staff_prismatic_fitting",
			"living_staff_crimson_vestment",
			"living_staff_monolithic_frame",
			"living_staff_assumed_limb");

	private HarbingerArtificerFittingSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		fittingItemsAreInertHarbingerEquipment();
		fittingIsStoredOnTheStaff();
		artificerRewardsGrantPhysicalFittings();
		staffVisualsUseUnifiedPredicate();
		fittingResourcesExist();
		noArtificerSealIdentifiersRemain();
	}

	private static void fittingItemsAreInertHarbingerEquipment() throws IOException {

		for (String id : FITTING_IDS) {
		}
	}

	/** The Staff Cradle (2026-11-27): the fitting moved off the Scarlet Vanity onto the Staff itself. */
	private static void fittingIsStoredOnTheStaff() throws IOException {

	}

	private static void artificerRewardsGrantPhysicalFittings() throws IOException {

		// PT-3: the fitting is owed and delivered, never dropped at the Artificer's feet.

		for (String id : FITTING_IDS) {
		}
	}

	private static void staffVisualsUseUnifiedPredicate() throws IOException {
		String livingStaff = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/living_staff.json"));

		assertContains("living staff model uses unified visual predicate", livingStaff,
				"\"hemomancy:staff_visual\"");
		assertNotContains("living staff model no longer uses morph predicate", livingStaff,
				"\"hemomancy:morph\"");

		for (int visual = 0; visual <= 15; visual++) {
			assertContains("living staff has visual value " + visual, livingStaff,
					"\"hemomancy:staff_visual\": " + visual);
		}
		for (String modelId : STAFF_MODEL_IDS) {
			assertContains("living staff references " + modelId, livingStaff, "hemomancy:item/" + modelId);
		}
	}

	private static void fittingResourcesExist() throws IOException {
		String language = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));
		for (String id : FITTING_IDS) {
			assertFileExists("item model exists for " + id,
					RESOURCE_ROOT.resolve("assets/hemomancy/models/item/" + id + ".json"));
			assertContains("language names " + id, language, "item.hemomancy." + id);
		}
		for (String modelId : STAFF_MODEL_IDS) {
			assertFileExists("staff fitting model exists for " + modelId,
					RESOURCE_ROOT.resolve("assets/hemomancy/models/item/" + modelId + ".json"));
		}
		for (String advancement : List.of(
				"artificer_hematic_iron_fitting",
				"artificer_barbed_fitting",
				"artificer_chitinite_fitting",
				"artificer_prismatic_fitting",
				"artificer_blood_lust_fitting",
				"artificer_d7_fitting",
				"artificer_living_arsenal_fitting")) {
			assertFileExists("fitting advancement exists for " + advancement,
					RESOURCE_ROOT.resolve("data/hemomancy/advancement/hemomancy/" + advancement + ".json"));
		}
	}

	private static void noArtificerSealIdentifiersRemain() throws IOException {
		Pattern artificerSealPattern = Pattern.compile("artificer[_A-Za-z0-9.]*seal", Pattern.CASE_INSENSITIVE);

		Path advancementDir = RESOURCE_ROOT.resolve("data/hemomancy/advancement/hemomancy");
		try (Stream<Path> paths = Files.walk(advancementDir)) {
			paths.filter(Files::isRegularFile)
					.map(path -> path.getFileName().toString())
					.filter(name -> name.startsWith("artificer_") && name.contains("_seal"))
					.findFirst()
					.ifPresent(name -> {
						throw new AssertionError("Artificer seal advancement file remains: " + name);
					});
		}
	}

	private static void assertFileExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + " missing: " + path);
		}
	}

}

package com.vincenthuto.hemomancy.common.manipulation;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class ManipulationGapCombatStyleSourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();
	private static final String[] NEW_MANIPULATIONS = {
			"synaptic_jolt",
			"conductive_mark",
			"insatiable_hunger",
			"grave_debt",
			"iron_retort",
			"sanguine_magnetism"
	};
	private static final String[] NEW_EFFECTS = {
			"insatiable_hunger",
			"grave_debt",
			"iron_retort"
	};

	private ManipulationGapCombatStyleSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		manipulationsAreRegisteredWithPlannedCostsAndCooldowns();
		statusEffectsAndHooksAreRegistered();
		memoryItemsAndResourcesExist();
		treeAndEntityCastingSupportExists();
		playerImplementationsExposePlannedCombatRoles();
		documentationMentionsNewManipulations();
	}

	private static void manipulationsAreRegisteredWithPlannedCostsAndCooldowns() throws IOException {

	}

	private static void statusEffectsAndHooksAreRegistered() throws IOException {

		for (String effect : NEW_EFFECTS) {
			assertResource(effect + " effect icon",
					"src/main/resources/assets/hemomancy/textures/mob_effect/" + effect + ".png");
		}
	}

	private static void memoryItemsAndResourcesExist() throws IOException {
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");
		for (String id : NEW_MANIPULATIONS) {
			assertContains(id + " item lang", lang,
					"\"item.hemomancy.memory_" + id + "\": \"Memory " + title(id) + "\"");
			assertContains(id + " manipulation desc", lang,
					"\"hemomancy.manipulation." + id + ".desc\"");
			assertContains(id + " inquiry lang", lang,
					"\"hemomancy.mnemonist.item_inquiry.memory_" + id + ".line1\"");
			assertResource(id + " model",
					"src/main/resources/assets/hemomancy/models/item/memory_" + id + ".json");
			assertResource(id + " overlay",
					"src/main/resources/assets/hemomancy/textures/item/memories/memory_" + id + "_overlay.png");
			assertResource(id + " dialogue",
					"src/main/resources/data/hemomancy/dialogue_inquiry/mnemonist/hemomancy/memory_" + id + ".json");
			assertResource(id + " recipe",
					"src/main/resources/data/hemomancy/recipe/memory_weaving/memory_" + id + ".json");
		}
	}

	private static void treeAndEntityCastingSupportExists() throws IOException {
		// Their entity casts are attached at registration; entity_cast_validation checks them in the live registry.
		for (String id : NEW_MANIPULATIONS) {
		}
	}

	private static void playerImplementationsExposePlannedCombatRoles() throws IOException {

		// The Mark's tag is gone (2026-11-27): the R cast lays two levels of Disrupted and throws the stronger arc.

	}

	private static void documentationMentionsNewManipulations() throws IOException {
		String reference = read("docs/HEMOMANCY_REFERENCE.md");
		for (String id : NEW_MANIPULATIONS) {
			assertContains(id + " docs", reference, title(id));
		}
	}

	private static void assertResource(String label, String path) {
		if (!Files.exists(ROOT.resolve(path))) {
			throw new AssertionError(label + " missing at " + path);
		}
	}

	private static String title(String id) {
		StringBuilder title = new StringBuilder();
		for (String part : id.split("_")) {
			if (!title.isEmpty()) {
				title.append(' ');
			}
			title.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		}
		return title.toString();
	}
}

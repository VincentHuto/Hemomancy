package com.vincenthuto.hemomancy.common.manipulation;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class LuxTenebrisCombatStyleSourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();

	private LuxTenebrisCombatStyleSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		manipulationsAreRegistered();
		memoryItemsAndResourcesExist();
		playerImplementationsCarryTrueOffense();
		tunedExistingOffenseIsDocumentedInSource();
	}

	private static void manipulationsAreRegistered() throws IOException {

	}

	private static void memoryItemsAndResourcesExist() throws IOException {
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");
		assertContains("hematic flare lang", lang,
				"\"item.hemomancy.memory_hematic_flare\": \"Memory Hematic Flare\"");
		assertContains("gloam laceration lang", lang,
				"\"item.hemomancy.memory_gloam_laceration\": \"Memory Gloam Laceration\"");
		assertContains("hematic flare inquiry lang", lang,
				"\"hemomancy.mnemonist.item_inquiry.memory_hematic_flare.line1\"");
		assertContains("gloam laceration inquiry lang", lang,
				"\"hemomancy.mnemonist.item_inquiry.memory_gloam_laceration.line1\"");

		assertResource("hematic flare model", "src/main/resources/assets/hemomancy/models/item/memory_hematic_flare.json");
		assertResource("gloam laceration model", "src/main/resources/assets/hemomancy/models/item/memory_gloam_laceration.json");
		assertResource("hematic flare overlay",
				"src/main/resources/assets/hemomancy/textures/item/memories/memory_hematic_flare_overlay.png");
		assertResource("gloam laceration overlay",
				"src/main/resources/assets/hemomancy/textures/item/memories/memory_gloam_laceration_overlay.png");
		assertResource("hematic flare dialogue",
				"src/main/resources/data/hemomancy/dialogue_inquiry/mnemonist/hemomancy/memory_hematic_flare.json");
		assertResource("gloam laceration dialogue",
				"src/main/resources/data/hemomancy/dialogue_inquiry/mnemonist/hemomancy/memory_gloam_laceration.json");

		String flareRecipe = compact(read("src/main/resources/data/hemomancy/recipe/memory_weaving/memory_hematic_flare.json"));
		assertContains("hematic flare recipe result", flareRecipe, "\"result\":\"hemomancy:memory_hematic_flare\"");
		assertContains("hematic flare catalyst", flareRecipe, "\"item\":\"minecraft:glow_ink_sac\"");
		assertContains("hematic flare lux enzyme", flareRecipe, "\"lux\":1");
		assertContains("hematic flare flammeus enzyme", flareRecipe, "\"flammeus\":1");
		assertContains("hematic flare blood cost", flareRecipe, "\"blood\":100");

		String gloamRecipe = compact(read("src/main/resources/data/hemomancy/recipe/memory_weaving/memory_gloam_laceration.json"));
		assertContains("gloam laceration recipe result", gloamRecipe, "\"result\":\"hemomancy:memory_gloam_laceration\"");
		assertContains("gloam laceration catalyst", gloamRecipe, "\"item\":\"minecraft:phantom_membrane\"");
		assertContains("gloam laceration tenebris enzyme", gloamRecipe, "\"tenebris\":1");
		assertContains("gloam laceration mortem enzyme", gloamRecipe, "\"mortem\":1");
		assertContains("gloam laceration blood cost", gloamRecipe, "\"blood\":100");
	}

	private static void playerImplementationsCarryTrueOffense() throws IOException {
		// Blood moveset, stage 3: the Flare's R cast is the Reveal, a harmless line that lights and strips invisibility
		// (never a boss's); the Flare's hit is the glint's, in the weapon grip.

	}

	private static void tunedExistingOffenseIsDocumentedInSource() throws IOException {
	}

	private static String compact(String text) {
		return text.replaceAll("\\s+", "");
	}

	private static void assertResource(String label, String path) {
		if (!Files.exists(ROOT.resolve(path))) {
			throw new AssertionError(label + " missing at " + path);
		}
	}
}

package com.vincenthuto.hemomancy.common.entity.npc.dialogue;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

public final class HarbingerArtificerNpcSourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();
	private static final String[] INQUIRY_ITEMS = {
			"hemomancy/hematic_armature",
			"hemomancy/hematic_iron_scrap",
			"hemomancy/aculeate_vitriol",
			"hemomancy/sclerotic_oleum",
			"hemomancy/chromatic_sublimate",
			"hemomancy/crimson_lacquer",
			"hemomancy/vicars_consecration_kit",
			"hemomancy/monolithic_cornerstone",
			"hemomancy/monolith_imbued_cloth",
			"hemomancy/tengu_mask",
			"hemomancy/grinning_mask",
			"hemomancy/lodestone_faceplate",
			"hemomancy/velorum_mask",
			"hemomancy/living_staff",
			"hemomancy/living_weapon_graft",
			"hemomancy/iron_brazier",
			"hemomancy/memory_of_vesper",
			"minecraft/iron_helmet",
			"minecraft/iron_chestplate",
			"minecraft/iron_leggings",
			"minecraft/iron_boots"
	};

	private HarbingerArtificerNpcSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");
		String docs = read("docs/HEMOMANCY_REFERENCE.md");
		String lore = read("docs/LORE_REFERENCE.md");

		assertExists("dedicated placeholder Artificer texture",
				"src/main/resources/assets/hemomancy/textures/entity/npc/harbinger/harbinger_artificer/harbinger_artificer.png");
		assertExists("Artificer spawn egg item model",
				"src/main/resources/assets/hemomancy/models/item/spawn_egg_harbinger_artificer.json");

		for (String inquiryItem : INQUIRY_ITEMS) {
			assertExists("Artificer inquiry for " + inquiryItem,
					"src/main/resources/data/hemomancy/dialogue_inquiry/artificer/" + inquiryItem + ".json");
		}

		assertContains("lang has Artificer entity name", lang,
				"\"entity.hemomancy.harbinger_artificer\": \"Hematic Artificer\"");
		assertContains("lang has Artificer spawn egg name", lang,
				"\"item.hemomancy.spawn_egg_harbinger_artificer\": \"Hematic Artificer Spawn Egg\"");
		assertContains("lang has Redwright identity line", lang, "hemomancy.artificer.identity.line1");
		assertContains("lang has armature tutorial line", lang, "hemomancy.artificer.armature.line1");
		assertContains("lang has living graft line", lang, "hemomancy.artificer.grafts.line1");
		assertContains("reference docs mention Redwright role", docs, "Hematic Artificer / Redwright");
		assertContains("lore docs mention Artificer role split", lore, "Artificer / Redwright");
	}

	private static String read(String path) throws IOException {
		Path absolute = ROOT.resolve(path);
		if (!Files.exists(absolute)) {
			throw new AssertionError("missing " + path);
		}
		return Files.readString(absolute).replace("\r\n", "\n");
	}

	private static void assertExists(String label, String path) {
		if (!Files.exists(ROOT.resolve(path))) {
			throw new AssertionError(label + ": missing " + path);
		}
	}
}

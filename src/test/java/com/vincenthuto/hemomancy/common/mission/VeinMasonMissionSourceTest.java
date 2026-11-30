package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class VeinMasonMissionSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	@Test
	void veinMasonMissionIsWired() throws IOException {
		anchoriteEntityAndClientWiringExists();
		anchoriteLessonUsesHighestTemperPattern();
		vicarDirectsAdeptPlayersToMasonsRespite();
		masonsRespiteWorldgenTemplateExists();
		ledgerTracksVeinMasonAssignment();
	}

	private static void anchoriteEntityAndClientWiringExists() throws IOException {
		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		assertContains("anchorite language exists", lang,
				"\"entity.hemomancy.harbinger_cicatrix_anchorite\": \"Cicatrix Anchorite\"");
	}

	private static void anchoriteLessonUsesHighestTemperPattern() throws IOException {
		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		assertContains("first lesson advancement resource exists", read(RESOURCE_ROOT.resolve(
				"data/hemomancy/advancement/hemomancy/vein_mason_first_lesson.json")),
				"advancements.hemomancy.vein_mason_first_lesson.title");
		assertContains("reward advancement resource exists", read(RESOURCE_ROOT.resolve(
				"data/hemomancy/advancement/hemomancy/vein_mason_reward_claimed.json")),
				"advancements.hemomancy.vein_mason_reward_claimed.title");
		assertContains("anchorite line mentions Vein-Mason title", lang, "Vein-Mason");
		assertContains("anchorite line coaches brazier", lang, "empty, lit Iron Brazier");
	}

	private static void vicarDirectsAdeptPlayersToMasonsRespite() throws IOException {
		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		assertContains("map has not-found language", lang, "item.hemomancy.masons_respite_map.not_found");
	}

	private static void masonsRespiteWorldgenTemplateExists() throws IOException {
		String structureJson = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/worldgen/structure/masons_respite.json"));
		String structureSet = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/worldgen/structure_set/masons_respite.json"));
		String startPool = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/worldgen/template_pool/masons_respite/start_pool.json"));
		String biomeTag = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/tags/worldgen/biome/has_structure/masons_respite.json"));
		String mapTag = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/tags/worldgen/structure/masons_respite_map_targets.json"));
		String templateText = readCompressedTemplate(RESOURCE_ROOT.resolve(
				"data/hemomancy/structure/masons_respite.nbt"));

		assertContains("masons respite structure json uses registered type", structureJson,
				"\"type\": \"hemomancy:masons_respite\"");
		assertContains("masons respite structure set references structure", structureSet,
				"\"structure\": \"hemomancy:masons_respite\"");
		assertContains("masons respite template pool references nbt", startPool,
				"\"location\": \"hemomancy:masons_respite\"");
		assertContains("masons respite biome tag exists", biomeTag, "minecraft:forest");
		assertContains("masons respite map target tag references structure", mapTag, "hemomancy:masons_respite");
		assertContains("masons respite template has the Somnolent Seat the carve starts from", templateText,
				"hemomancy:somnolent_seat");
		assertNotContains("masons respite template keeps no retired scar station", templateText, "hemomancy:scar_station");
		assertContains("masons respite template has mason effigy", templateText, "hemomancy:mason_effigy");
		assertContains("masons respite template has brazier", templateText, "hemomancy:iron_brazier");
	}

	private static void ledgerTracksVeinMasonAssignment() throws IOException {
		String lang = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));
		String docs = read(Path.of("docs/HEMOMANCY_REFERENCE.md"));

		assertContains("ledger language title exists", lang,
				"screen.hemomancy.harbinger_assignment_ledger.vein_mason.title");
		assertContains("ledger language names reward", lang,
				"screen.hemomancy.harbinger_assignment_ledger.vein_mason.reward");
		assertContains("docs mention Masons Respite", docs, "Masons Respite");
		assertContains("docs mention Vein-Mason", docs, "Vein-Mason");
	}

	private static String readCompressedTemplate(Path path) throws IOException {
		if (!Files.exists(path)) {
			throw new AssertionError("missing " + path);
		}
		try (GZIPInputStream input = new GZIPInputStream(new ByteArrayInputStream(Files.readAllBytes(path)))) {
			return new String(input.readAllBytes(), StandardCharsets.ISO_8859_1);
		}
	}
}

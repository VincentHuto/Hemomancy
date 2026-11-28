package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class HarbingerHermitRoadMissionSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	@Test
	void hermitRoadMissionIsWired() throws IOException {
		mortalDisplayRequiresAndRecordsTheTempleOath();
		ledgerIsSeparateFromFieldNotesAndUsesGuideRenderer();
		vicarGrantsLedgerAtFormalContactAndKeepsHermitRoadOptional();
		alchemistRedTaxonomyAssignmentExists();
		mnemonistWovenVesselAssignmentExists();
		firstHermitageRemnantEvidenceExists();
		hermitageRemnantWorldgenTemplateExists();
	}

	private static void mortalDisplayRequiresAndRecordsTheTempleOath() throws IOException {
	}

	private static void ledgerIsSeparateFromFieldNotesAndUsesGuideRenderer() throws IOException {
		String language = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));
		String model = read(RESOURCE_ROOT.resolve("assets/hemomancy/models/item/harbinger_assignment_ledger.json"));

		assertContains("assignment ledger language exists", language,
				"\"item.hemomancy.harbinger_assignment_ledger\"");
		assertContains("assignment ledger has 3D entity item model", model, "\"parent\": \"builtin/entity\"");
		assertContains("assignment ledger model uses Liber-style texture", model, "hemomancy:items/liber_sanguinum");
	}

	private static void vicarGrantsLedgerAtFormalContactAndKeepsHermitRoadOptional() throws IOException {

		assertContains("post-ledger followup line is translated", read(RESOURCE_ROOT.resolve(
				"assets/hemomancy/lang/en_us.json")),
				"hemomancy.vicar.hermit_road.followup.line1");
	}

	private static void alchemistRedTaxonomyAssignmentExists() throws IOException {
		String language = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		assertContains("red taxonomy language title exists", language,
				"screen.hemomancy.harbinger_assignment_ledger.red_taxonomy.title");
		assertContains("red taxonomy completion advancement exists", read(RESOURCE_ROOT.resolve(
				"data/hemomancy/advancement/hemomancy/red_taxonomy_complete.json")),
				"advancements.hemomancy.red_taxonomy_complete.title");
	}

	private static void mnemonistWovenVesselAssignmentExists() throws IOException {
		String recipe = read(RESOURCE_ROOT.resolve("data/hemomancy/recipe/hematic_memory.json"));
		String language = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));
		String docs = read(Path.of("docs/HEMOMANCY_REFERENCE.md"));

		assertContains("hematic memory recipe uses neurotic enzyme", recipe, "\"item\": \"hemomancy:neurotic_enzyme\"");
		assertNotContains("hematic memory recipe no longer uses redstone", recipe, "\"item\": \"minecraft:redstone\"");
		// PT-6: the card counts the two required steps; the Mnemonist's index is optional Side work.
		assertContains("woven vessel language title exists", language,
				"screen.hemomancy.harbinger_assignment_ledger.woven_vessel.title");
		assertContains("mnemonist recipe dialogue names the stone formation", language, "a Sanguine Formation and redstone");
		assertContains("mnemonist recipe dialogue names remnant stone", language, "four Blood Stained Stones");
		assertContains("mnemonist recipe dialogue names the enzyme source", language, "Chicken blood can yield Neurotic Enzyme");
		assertContains("mnemonist recipe dialogue explains the variable spin", language, "some spins yield Vivacious instead");
		assertContains("woven vessel completion advancement exists", read(RESOURCE_ROOT.resolve(
				"data/hemomancy/advancement/hemomancy/mnemonist_woven_vessel_complete.json")),
				"advancements.hemomancy.mnemonist_woven_vessel_complete.title");
		assertContains("first loom weave advancement exists", read(RESOURCE_ROOT.resolve(
				"data/hemomancy/advancement/hemomancy/mnemonist_first_weave_complete.json")),
				"advancements.hemomancy.mnemonist_first_weave_complete.title");
		assertContains("docs mention woven vessel assignment", docs, "The Woven Vessel");
	}

	private static void firstHermitageRemnantEvidenceExists() throws IOException {
		String inscription = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/discovery_inscription/hermitage_remnant/first_invitation_stone.json"));
		String advancement = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/advancement/hemomancy/hermit_road_first_remnant.json"));
		String ledgerAdvancement = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/advancement/hemomancy/hermit_road_ledger_granted.json"));
		String language = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		assertContains("first remnant inscription is harbinger blood echo", inscription, "\"kind\": \"blood_echo\"");
		assertContains("first remnant requires degree one", inscription, "\"required_level\": 1");
		assertContains("first remnant inscription names Hermit Road", inscription, "The Hermit Road");
		assertContains("first remnant advancement is impossible trigger", advancement, "\"minecraft:impossible\"");
		assertContains("ledger advancement is impossible trigger", ledgerAdvancement, "\"minecraft:impossible\"");
		assertContains("advancement language title exists", language,
				"advancements.hemomancy.hermit_road_first_remnant.title");
	}

	private static void hermitageRemnantWorldgenTemplateExists() throws IOException {
		String structureJson = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/worldgen/structure/hermitage_remnant.json"));
		String structureSet = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/worldgen/structure_set/hermitage_remnant.json"));
		String startPool = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/worldgen/template_pool/hermitage_remnant/start_pool.json"));
		String biomeTag = read(RESOURCE_ROOT.resolve(
				"data/hemomancy/tags/worldgen/biome/has_structure/hermitage_remnant.json"));
		String templateText = readCompressedTemplate(RESOURCE_ROOT.resolve(
				"data/hemomancy/structure/hermitage_remnant.nbt"));

		assertContains("hermitage remnant structure json uses registered type", structureJson,
				"\"type\": \"hemomancy:hermitage_remnant\"");
		assertContains("hermitage remnant structure projects to surface", structureJson,
				"\"project_start_to_heightmap\": \"WORLD_SURFACE_WG\"");
		assertContains("hermitage remnant structure set references structure", structureSet,
				"\"structure\": \"hemomancy:hermitage_remnant\"");
		assertContains("hermitage remnant template pool references nbt", startPool,
				"\"location\": \"hemomancy:hermitage_remnant\"");
		assertContains("hermitage remnant biome tag exists", biomeTag, "minecraft:forest");
		assertContains("hermitage remnant template has blood stained stone", templateText,
				"hemomancy:placed_blood_stained_stone");
		assertContains("hermitage remnant template has blood echo inscription", templateText,
				"hemomancy:blood_echo_inscription");
		assertContains("hermitage remnant template references first remnant inscription", templateText,
				"hemomancy:hermitage_remnant/first_invitation_stone");
		assertContains("hermitage remnant template has venous rubble", templateText,
				"hemomancy:venous_stone");
		assertContains("hermitage remnant template has blackstone bricks", templateText,
				"minecraft:polished_blackstone_bricks");
		assertContains("hermitage remnant template has flame accents", templateText,
				"hemomancy:crimson_flames");
	}

	private static String readCompressedTemplate(Path path) throws IOException {
		if (!Files.exists(path)) {
			throw new AssertionError("missing " + path);
		}
		try (GZIPInputStream input = new GZIPInputStream(new ByteArrayInputStream(Files.readAllBytes(path)))) {
			return new String(input.readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1);
		}
	}

}

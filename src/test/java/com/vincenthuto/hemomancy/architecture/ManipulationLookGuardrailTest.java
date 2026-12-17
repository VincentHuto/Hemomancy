package com.vincenthuto.hemomancy.architecture;

import com.vincenthuto.hemomancy.client.render.world.looks.SchoolLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The manipulation looks pass (2026-12-07): every look in scope is its own class in its school's package under
 * {@code client/render/world/looks/<school>/}, registered by form from that school's {@code <School>Looks} registrar,
 * and the renderer asks {@code SchoolLooks} for every cue before it falls back to the old drawing. So a school's builder
 * adds or replaces a look in its own files and never edits a shared switch. The forms below are the appendix rows of
 * {@code docs/superpowers/specs/2026-12-07-manipulation-looks-appendix.md} that a cue draws, less what the spec puts
 * out of scope (the waking, impacts, outpouring, the RV-23 basics); the plain kit's cue looks are plain blood's.
 */
class ManipulationLookGuardrailTest {
	private static final String LOOKS = "client/render/world/looks/";
	private static final String LOOK_PACKAGE = "com.vincenthuto.hemomancy.client.render.world.looks.";
	static final List<String> SCHOOLS = List.of("animus", "flammeus", "ductilis", "lux", "mortem", "congeatio", "ferric",
			"tenebris", "plain");

	/** Each school's in-scope forms: the cue forms its looks draw today. */
	static final Map<String, List<Form>> IN_SCOPE = new LinkedHashMap<>();
	static {
		IN_SCOPE.put("animus", List.of(Form.BLOOD_SPLASH, Form.MORTAR_CHARGE, Form.BINDING_HEAVE, Form.CLOUD,
				Form.ANEURYSM_CHARGE, Form.ANEURYSM_RUPTURE, Form.GROWTH, Form.CROWN, Form.CROWN_CHARGE, Form.TITHE_CHAIN,
				Form.TITHE_VESSEL, Form.TITHE_RELEASE, Form.RUPTURE));
		IN_SCOPE.put("flammeus", List.of(Form.FLAME_CONJURE, Form.FLAME_PAINT_HELD, Form.FORGE, Form.IGNITION, Form.GLASS,
				Form.GLASS_CHARGE, Form.VITRIC_SEED, Form.VITRIC_SEED_ANNEALED, Form.VITRIC_SEED_BURST, Form.CAUTERIZE,
				Form.CAUTERY_GUARD, Form.CAUTERY_DRINK, Form.CAUTERY_VENT, Form.UPDRAFT, Form.UPDRAFT_LAUNCH, Form.UPDRAFT_HANG,
				Form.UPDRAFT_SLAM, Form.SEARING_LASH, Form.FURNACE, Form.PHOENIX, Form.PHOENIX_READY));
		IN_SCOPE.put("ductilis", List.of(Form.NERVE_HIT, Form.SYNAPTIC_WEB, Form.LIGHTNING_CHARGE, Form.MARIONETTE_TETHER,
				Form.MARIONETTE_ORDER, Form.GAZE_CHARGE, Form.GAZE_GRIP, Form.GAZE_SLAM, Form.MARK, Form.NERVE_PULSE,
				Form.SALTATORY_STEP, Form.CIRCUIT, Form.THREAD, Form.THREAD_CHARGE, Form.COMMAND, Form.SOVEREIGN_LASH,
				Form.PARALYSIS));
		IN_SCOPE.put("lux", List.of(Form.FLARE, Form.FLARE_GLINT, Form.WHITE_VERDICT, Form.VERDICT_CHARGE, Form.VERDICT,
				Form.BEACON, Form.LUX_MENDING, Form.SPECULAR_PANE, Form.PANE_RETURN, Form.RADIANT_WAKE, Form.WAKE_GLIDE,
				Form.EYE_CHARGE, Form.EYE_BEAM, Form.EYE_APERTURE, Form.EYE_GROWTH));
		IN_SCOPE.put("mortem", List.of(Form.WOUND, Form.REAPING_CUT, Form.MORTEM_BURST, Form.HUNGER_WRENCH, Form.HUNGER,
				Form.HUNGER_COLLAPSE, Form.HUNGER_DRAW, Form.HUNGER_BITE, Form.GRAVE, Form.GRAVE_REFUND, Form.BLACK_HEART,
				Form.BLACKHEART_RUPTURE, Form.BELL, Form.BELL_CHARGE, Form.COMMUNION, Form.MORTEM_CONJURE, Form.CONTAGION,
				Form.ROT_INFECTION, Form.PLEDGE, Form.PLEDGE_OWED, Form.GRAVEWALK, Form.GRAVE_RISE, Form.BLOOM_FIELD,
				Form.BLOOM_IGNITION, Form.BLOOM_COLONY, Form.DRAIN));
		IN_SCOPE.put("congeatio", List.of(Form.ICE, Form.FROST_ADVANCE, Form.CRUOR_BREAK, Form.CRUOR_FORM,
				Form.CRUOR_SURFACE, Form.CRYOGENIC_PULSE, Form.BONE, Form.RIMEBOUND, Form.ICE_CHARGE, Form.GLACIAL_COURSE,
				Form.CRYSTALLINE_BLOOM, Form.STILLNESS, Form.CRUOR_JAVELIN, Form.RIME_SPLASH, Form.HOUR_FIELD,
				Form.HOUR_PRESERVE, Form.HOUR_STILL));
		IN_SCOPE.put("ferric", List.of(Form.NEEDLE_CHARGE, Form.FAN_CHARGE, Form.LANCE_CHARGE, Form.RETORT,
				Form.RETORT_GUARD, Form.RETORT_REPEL, Form.IRON_HEART, Form.IRON_CHARGE, Form.MAGNET, Form.IRON_FORK,
				Form.FERRIC_RECOIL, Form.CHOIR, Form.LODESTONE_COLLAPSE, Form.ORE, Form.FERRIC_IMPACT, Form.LODESTONE_FIELD));
		IN_SCOPE.put("tenebris", List.of(Form.UMBRA_SLASH, Form.VEIL_SLIP, Form.VEIL, Form.SHADE_STEP, Form.TELEPORT,
				Form.UMBRA_ARRIVAL, Form.UMBRAL_FIELD, Form.UMBRA_MIST, Form.WELL, Form.WELL_CHARGE, Form.UMBRAL_REND));
		IN_SCOPE.put("plain", List.of(Form.ANIMUS_IMPACT, Form.ANIMUS_CONJURE, Form.RIPOSTE, Form.RIPOSTE_STRIKE));
	}

	/**
	 * The materials each school's looks may name; {@code PLAIN} (plain blood) is everyone's, where the mechanic is blood.
	 * Animus's is Animus's own, and the plain kit's, which draws Animus with Animus set at the Staff Cradle.
	 */
	private static final Map<String, Set<String>> MATERIALS = Map.of(
			"animus", Set.of("ANIMUS"),
			"plain", Set.of("ANIMUS"),
			"flammeus", Set.of("FLAMMEUS", "FLAME", "MOLTEN", "GLASS"),
			"ductilis", Set.of("DUCTILIS"),
			"lux", Set.of("LUX"),
			"mortem", Set.of("MORTEM", "PUTRICIEL_ROT"),
			"congeatio", Set.of("CONGEATIO", "CRUOR", "RIME"),
			"ferric", Set.of("FERRIC"),
			"tenebris", Set.of("TENEBRIS", "UMBRA"));
	private static final Set<String> SHARED_MATERIALS = Set.of("PLAIN");
	private static final Set<String> ALL_MATERIALS = Set.of("ANIMUS", "MORTEM", "DUCTILIS", "FERRIC", "FLAMMEUS",
			"CONGEATIO", "LUX", "TENEBRIS", "FLAME", "MOLTEN", "GLASS", "CRUOR", "RIME", "UMBRA", "PUTRICIEL_ROT");
	private static final Pattern MATERIAL = Pattern.compile("Materials?\\.([A-Z][A-Z_]+)\\b");

	/** SHA-256 of today's Animus shader (LF line ends), pinned at HEAD on 2026-12-07: the groundwork never edits it. */
	private static final Map<String, String> ANIMUS_SHADER = Map.of(
			"manipulation_animus.fsh", "3a7292d59582dfc8ce47ad93221fb3c26d7da3a8e17025910f905c0901efe062",
			"manipulation_animus.json", "601691df4005910d4e252a83dd2cb36267110f0dc94ada5e248c104f46f3f472",
			"manipulation_animus.vsh", "2435ac10fe9f0a0b5c1c69118e35000c644868b9be3233e5e242e17ce0ce9b9f");

	@Test
	void everyInScopeFormDispatchesThroughItsSchoolsLook() {
		SchoolLooks.registerAll();
		List<String> wrong = new ArrayList<>();
		for (var school : IN_SCOPE.entrySet())
			for (Form form : school.getValue()) {
				var look = SchoolLooks.of(form);
				if (look.isEmpty()) wrong.add(form + " has no look");
				else if (!look.get().getClass().getPackageName().equals(LOOK_PACKAGE + school.getKey()))
					wrong.add(form + " is drawn by " + look.get().getClass().getName() + ", not a " + school.getKey() + " look");
			}
		assertEquals(List.of(), wrong);
		String renderer = SourceAssertions.readMainJava("client/render/world/ManipulationVisualRenderer.java");
		String render = SourceAssertions.methodBody(renderer, "public static void render(");
		SourceAssertions.assertContains("the cue loop asks the school's look first", render, "SchoolLooks.of(packet.form())");
		SourceAssertions.assertContains("and falls back to the old drawing", render, "drawCue(ctx)");
	}

	@Test
	void onlyASchoolsRegistrarRegistersLooks() throws Exception {
		List<String> wrong = new ArrayList<>();
		try (Stream<Path> files = Files.walk(RepoPaths.MAIN_JAVA)) {
			for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				String relative = RepoPaths.MAIN_JAVA.relativize(file).toString().replace('\\', '/');
				if (relative.equals(LOOKS + "SchoolLooks.java")) continue;
				if (!SourceAssertions.read(file).contains("SchoolLooks.register(")) continue;
				if (!isRegistrar(relative)) wrong.add(relative);
			}
		}
		assertEquals(List.of(), wrong, "register looks only from client/render/world/looks/<school>/<School>Looks.java");
	}

	@Test
	void theLooksPackageHoldsOnlyTheNineSchools() throws Exception {
		Path root = RepoPaths.mainJava(LOOKS);
		List<String> found = new ArrayList<>();
		try (Stream<Path> entries = Files.list(root)) {
			for (Path entry : entries.toList()) {
				String name = entry.getFileName().toString();
				if (Files.isDirectory(entry)) {
					if (!SCHOOLS.contains(name)) found.add("folder " + name);
				} else if (!List.of("ManipulationLook.java", "LookContext.java", "SchoolLooks.java").contains(name)) {
					found.add("file " + name);
				}
			}
		}
		assertEquals(List.of(), found);
		for (String school : SCHOOLS) {
			Path folder = root.resolve(school);
			assertTrue(Files.isRegularFile(folder.resolve(registrar(school) + ".java")), school + " has its registrar");
			try (Stream<Path> files = Files.list(folder)) {
				for (Path file : files.toList()) {
					String name = file.getFileName().toString();
					assertTrue(name.equals(registrar(school) + ".java") || name.endsWith("Look.java"),
							school + "/" + name + " is a <Name>Look or the school's registrar");
				}
			}
		}
	}

	@Test
	void aSchoolsLooksNameNoOtherSchoolsMaterial() throws Exception {
		List<String> wrong = new ArrayList<>();
		for (String school : SCHOOLS) {
			try (Stream<Path> files = Files.walk(RepoPaths.mainJava(LOOKS + school))) {
				for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
					Matcher material = MATERIAL.matcher(SourceAssertions.read(file));
					while (material.find()) {
						String name = material.group(1);
						if (ALL_MATERIALS.contains(name) && !MATERIALS.get(school).contains(name)
								&& !SHARED_MATERIALS.contains(name))
							wrong.add(school + "/" + file.getFileName() + " names " + name);
					}
				}
			}
		}
		assertEquals(List.of(), wrong);
	}

	@Test
	void theGroundworkLeavesTheAnimusShaderAsItWas() throws Exception {
		for (var shader : ANIMUS_SHADER.entrySet()) {
			Path file = RepoPaths.ASSETS.resolve("shaders/core/world/" + shader.getKey());
			String text = Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n");
			String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest(text.getBytes(StandardCharsets.UTF_8)));
			assertEquals(shader.getValue(), hash, shader.getKey() + " changed: the plain split copies it, never edits it");
		}
	}

	/**
	 * Plain blood (the groundwork's part two): today's Animus shader is copied, never edited, as plain blood's, so
	 * every look drawn on either reads as it did; the Animus material only gains shapes from here.
	 */
	@Test
	void plainBloodIsTodaysAnimusShaderCopied() throws Exception {
		for (var shader : ANIMUS_SHADER.entrySet()) {
			String plain = shader.getKey().replace("manipulation_animus", "manipulation_plain");
			String text = Files.readString(RepoPaths.ASSETS.resolve("shaders/core/world/" + plain), StandardCharsets.UTF_8)
					.replace("\r\n", "\n").replace("hemomancy:world/manipulation_plain", "hemomancy:world/manipulation_animus");
			String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
			assertEquals(shader.getValue(), hash, plain + " is not today's Animus shader under plain blood's name");
		}
		String model = Files.readString(RepoPaths.ASSETS.resolve("shaders/core/world/manipulation_plain_model.json"),
				StandardCharsets.UTF_8);
		SourceAssertions.assertContains("the plain avatar's program", model, "\"vertex\": \"hemomancy:world/manipulation_plain\"");
		SourceAssertions.assertContains("the plain avatar's program", model, "\"fragment\": \"hemomancy:world/manipulation_plain\"");
	}

	/** Plain blood, Animus and Mortem each own their render types; the shared batch draws plain blood on its own shader. */
	@Test
	void plainBloodAnimusAndMortemOwnTheirHolders() {
		assertTrue(!Files.exists(RepoPaths.mainJava("client/render/world/AnimusMortemRenderTypes.java")),
				"the shared Animus and Mortem holder is split");
		SourceAssertions.assertContains("plain blood's holder", SourceAssertions.readMainJava(
				"client/render/world/PlainBloodRenderTypes.java"), "ShaderInit.MANIPULATION_PLAIN");
		SourceAssertions.assertContains("Animus's holder", SourceAssertions.readMainJava(
				"client/render/world/AnimusRenderTypes.java"), "ShaderInit.MANIPULATION_ANIMUS");
		SourceAssertions.assertContains("Mortem's holder", SourceAssertions.readMainJava(
				"client/render/world/MortemRenderTypes.java"), "ShaderInit.MANIPULATION_MORTEM");
		String thermal = SourceAssertions.readMainJava("client/render/world/ThermalRenderTypes.java");
		SourceAssertions.assertContains("the batch draws plain blood on plain blood", thermal, "case PLAIN -> PlainBloodRenderTypes.PLAIN");
		SourceAssertions.assertContains("and Animus on Animus", thermal, "case ANIMUS -> AnimusRenderTypes.ANIMUS");
	}

	/** Every plain-kit cue says, from its caster's Cradle Temper, whether it is plain blood; the client reads it per cue. */
	@Test
	void thePlainKitsCuesCarryThePlainBit() {
		Map<String, String> senders = new LinkedHashMap<>();
		senders.put("common/manipulation/verb/strand/StrandService.java", "PlainBlood.");
		senders.put("common/manipulation/animus/BloodRushManip.java", "PlainBlood.forCaster(");
		senders.put("common/manipulation/moveset/MoveService.java", "PlainBlood.forCaster(");
		senders.put("common/manipulation/animus/HematicRiposteEvents.java", "PlainBlood.forCaster(");
		senders.put("common/manipulation/moveset/GuardService.java", "PlainBlood.forCaster(");
		senders.put("common/capability/player/harbinger/cling/ClingService.java", "PlainBlood.forCaster(");
		senders.put("common/manipulation/animus/LivingLandSculpting.java", "PlainBlood.forCaster(");
		senders.put("common/entity/manipulation/LivingLandStrikeEntity.java", "PlainBlood.");
		senders.put("common/manipulation/impact/CastImpacts.java", "PlainBlood.impactDrawsPlain(");
		senders.put("common/network/capa/harbinger/PacketSyncTendonAnchor.java", "PlainBlood.drawsPlain(");
		for (var sender : senders.entrySet())
			SourceAssertions.assertContains(sender.getKey() + " says plain blood on its cue", SourceAssertions.readMainJava(sender.getKey()),
					sender.getValue());
		String renderer = SourceAssertions.readMainJava("client/render/world/ManipulationVisualRenderer.java");
		String accept = SourceAssertions.methodBody(renderer, "public static void accept(");
		SourceAssertions.assertContains("the cue's bit is read once, as it arrives", accept, "PlainBlood.marked(packet)");
		SourceAssertions.assertContains("and taken off before any look reads the count", accept, "PlainBlood.unmarked(packet)");
		SourceAssertions.assertContains("a look reads the cue's case", SourceAssertions.methodBody(renderer, "public static void render("),
				"cue.plain)");
	}

	private static boolean isRegistrar(String relative) {
		for (String school : SCHOOLS)
			if (relative.equals(LOOKS + school + "/" + registrar(school) + ".java")) return true;
		return false;
	}

	static String registrar(String school) {
		return Character.toUpperCase(school.charAt(0)) + school.substring(1) + "Looks";
	}
}

package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vincenthuto.hemomancy.common.init.MovesetGestureInit;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationRankGates;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.SomaticWeaveRules;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.upgrade.StationUpgradeCatalog;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.upgrade.StationUpgradeTier;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.upgrade.UpgradeStation;
import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blood moveset, stage 3 (the Loom and the Degrees): a move wakes only when its memory is known, and every memory is
 * woven at the Somatic Loom and burned at the Brazier. So every registered manipulation, and with it every base, school
 * and kit owner, has its {@code memory_weaving} recipe, unless it is reached another way and listed here with how.
 *
 * <p>Closing pass: every moveset owner (plain blood's, every Temper's school moves, every kit's held and light owners,
 * every gesture the Staff Cradle reads) has a recipe whose result is its own memory item; its rank maps to a Loom stage that
 * exists and opens no later than the memory's Degree; the school moves sit at the Degrees their designs state; and every
 * Temper meets the framework's targets (its light learnable by Degree 1, its guard and movement by Degree 3). Ranks,
 * school slots and owners are read from {@code ManipulationInit} as registered; the gesture tables from
 * {@link MovesetGestureInit}, the data the Staff Cradle reads. {@code MovesetUnlockGameTests} proves the same in play.
 */
class MovesetLoomCoverageTest {
	private static final Pattern REGISTERED = Pattern.compile("MANIPS\\.register\\(\"([a-z0-9_]+)\"");
	/** A kit move's paying owner, a lash kit's owner, or a base, school or movement owner's registration. */
	private static final Pattern OWNER = Pattern.compile("\\.(?:heavy|guard)\\(\"([a-z0-9_]+)\"|lashKit\\(\"([a-z0-9_]+)\"");

	/** Memories that are never woven, each with the route that teaches them instead. */
	private static final Map<String, String> NOT_WOVEN = Map.ofEntries(
			Map.entry("conjure_blade", "a Living weapon form, grafted at the Brazier"),
			Map.entry("conjure_axe", "a Living weapon form, grafted at the Brazier"),
			Map.entry("conjure_spear", "a Living weapon form, grafted at the Brazier"),
			Map.entry("conjure_claws", "a Living weapon form, grafted at the Brazier"),
			Map.entry("conjure_crossbow", "a Living weapon form, grafted at the Brazier"),
			Map.entry("conjure_torch", "a Living weapon form, grafted at the Brazier"),
			Map.entry("conjure_flail", "a Living weapon form, grafted at the Brazier"),
			Map.entry("conjure_sickle", "a Living weapon form, grafted from Vesper's memory"),
			Map.entry("conjure_harpoon", "the Whalesong Scrimshaw's form: the seated charm gives it, nobody learns it"),
			Map.entry("conjure_staff", "the Staff bond itself"),
			Map.entry("blood_projection", "a verb, granted at Degree 1"),
			Map.entry("blood_absorption", "a verb, granted at Degree 1"),
			Map.entry("thread_ripper", "the Ringmaster's gift at the Liberation"));

	@Test
	void everyMemoryIsWovenOrListedWithItsRoute() {
		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		TreeSet<String> registered = new TreeSet<>();
		Matcher registration = REGISTERED.matcher(init);
		while (registration.find()) registered.add(registration.group(1));
		assertTrue(registered.size() > 100, "too few registrations read from ManipulationInit: " + registered.size());

		TreeSet<String> owners = new TreeSet<>();
		Matcher owner = OWNER.matcher(init);
		while (owner.find()) owners.add(owner.group(1) != null ? owner.group(1) : owner.group(2));
		assertTrue(owners.size() >= 15, "too few kit owners read from ManipulationInit: " + owners);
		TreeSet<String> unregisteredOwners = new TreeSet<>(owners);
		unregisteredOwners.removeAll(registered);
		assertEquals(new TreeSet<>(), unregisteredOwners, "a kit names an owner that is not registered");

		Map<String, String> missing = new TreeMap<>();
		for (String id : registered) {
			if (NOT_WOVEN.containsKey(id)) continue;
			if (!Files.isRegularFile(recipe(id))) {
				missing.put(id, (owners.contains(id) ? "a moveset owner" : "a memory") + " with no Loom recipe");
			}
		}
		assertEquals(Map.of(), missing, "weave it at the Somatic Loom, or list it here with the route that teaches it");
	}

	@Test
	void theListedRoutesAreStillTrue() {
		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		Map<String, String> stale = new TreeMap<>();
		for (String id : NOT_WOVEN.keySet()) {
			if (!init.contains("MANIPS.register(\"" + id + "\"")) stale.put(id, "no longer registered");
			else if (Files.isRegularFile(recipe(id))) stale.put(id, "now has a Loom recipe");
		}
		assertEquals(Map.of(), stale, "drop these from the list");
	}

	// ── Closing pass: the moveset's owners, their Loom stages and Degrees ──

	private static final Pattern MEMORY_ITEM = Pattern.compile(
			"registerBloodMemoryItem\\(\"([a-z0-9_]+)\",\\s*ManipulationInit\\.([a-z0-9_]+)\\)");
	private static final Pattern RANK = Pattern.compile("EnumManipulationRank\\.([A-Z]+)");
	private static final Pattern REQUIRED_DEGREE = Pattern.compile("setRequiredDegree\\((\\d+)\\)");
	private static final Pattern CONSTRUCTED = Pattern.compile("([A-Z][A-Za-z0-9]*Manip)(?:\\(|::new)");
	private static final Pattern SCHOOL = Pattern.compile("->\\s*school\\(EnumBloodTemper\\.([A-Z]+),\\s*MovesetSlot\\.([A-Z]+),");
	private static final Pattern BASE = Pattern.compile("->\\s*base\\(");
	private static final Pattern MOVE_PART = Pattern.compile("->\\s*move\\(MovePart\\.([A-Z]+),");
	private static final List<String> TEMPERS = List.of("ANIMUS", "FLAMMEUS", "CONGEATIO", "FERRIC", "DUCTILIS", "LUX", "MORTEM",
			"TENEBRIS");

	/**
	 * The school moves and the new, re-ranked and merged memories with the Degree their school's design gives them
	 * ({@code docs/superpowers/specs/2026-11-26-blood-moveset-stage3-<school>.md}, "School moves" and "Re-ranks").
	 * Animus's light and movement are plain blood's (the whip tap and the rush, D0).
	 */
	private static final Map<String, Integer> DESIGN_DEGREE = Map.ofEntries(
			// Animus: plain light and movement, the parry, the slab its one school guard; the tide a Magister family.
			Map.entry("blood_lash", 0), Map.entry("blood_rush", 0), Map.entry("hematic_riposte", 1), Map.entry("hematic_slab", 3),
			Map.entry("hematic_tide", 5),
			// Flammeus: the sear, Cautery, the Updraft.
			Map.entry("searing_lash", 1), Map.entry("cauterizing_rebuke", 1), Map.entry("scalding_updraft", 0),
			// Congeatio: the rime string, the Rampart, the Course.
			Map.entry("cruor_javelin", 1), Map.entry("glacial_rampart", 1), Map.entry("glacial_course", 3),
			// Ferric: the flick, the Retort, the Recoil; Hematic Hewing re-ranked Summa to Mediocritas when the pickaxe form was
			// retired (2026-11-28), so the Staff digs from the bond.
			Map.entry("blood_needle", 0), Map.entry("iron_retort", 1), Map.entry("ferric_recoil", 1), Map.entry("hematic_hewing", 1),
			// Ductilis: the arc tap, the sheath, the signal run.
			Map.entry("synaptic_jolt", 0), Map.entry("sanguine_ward", 1), Map.entry("saltatory_conduction", 3),
			// Lux: the glint, the Pane, the Wake (re-ranked Magister to Summa); White Verdict a level-4 Flare form at D6.
			Map.entry("hematic_flare", 0), Map.entry("specular_pane", 3), Map.entry("radiant_wake", 3), Map.entry("white_verdict", 6),
			// Mortem: the reaping cut, the Dead Pledge, Gravewalk; Exsanguinate a Hunger form at D1.
			Map.entry("hemorrhage", 0), Map.entry("dead_pledge", 3), Map.entry("gravewalk", 3), Map.entry("exsanguinate", 1),
			// Tenebris: Gloam's tap, the slip, the shade step; Eclipse Well a Rend form at D6.
			Map.entry("gloam_laceration", 0), Map.entry("void_shroud", 0), Map.entry("umbral_step", 1), Map.entry("eclipse_well", 6));

	/** One registration as {@code ManipulationInit} declares it. */
	private record Registration(String id, EnumManipulationRank rank, int requiredDegree) {
		int learnDegree() {
			return Math.max(ManipulationRankGates.minDegreeForRank(rank), requiredDegree);
		}
	}

	@Test
	void everyMovesetOwnerWeavesItsOwnMemory() {
		Map<String, Registration> registry = registrations();
		Map<String, String> memoryOf = memoryItems();
		Map<String, List<String>> recipesFor = recipesByResult();
		Map<String, String> wrong = new TreeMap<>();
		movesetOwners().forEach((owner, why) -> {
			if (!registry.containsKey(owner)) {
				wrong.put(owner, why + ": named by the moveset but not registered");
				return;
			}
			if (NOT_WOVEN.containsKey(owner)) return;
			String item = memoryOf.get(owner);
			if (item == null) wrong.put(owner, why + ": no memory item teaches it");
			else if (!recipesFor.containsKey("hemomancy:" + item)) wrong.put(owner, why + ": no memory_weaving recipe makes hemomancy:" + item);
		});
		assertEquals(Map.of(), wrong, "every moveset owner is woven at the Somatic Loom into its own memory");
	}

	@Test
	void everyOwnersRankHasALoomStageThatOpensByItsDegree() {
		Map<String, Registration> registry = registrations();
		Map<String, String> memoryOf = memoryItems();
		Map<String, List<String>> recipesFor = recipesByResult();
		Map<String, String> wrong = new TreeMap<>();
		for (String owner : movesetOwners().keySet()) {
			Registration registration = registry.get(owner);
			if (registration == null || NOT_WOVEN.containsKey(owner)) continue;
			int stage = SomaticWeaveRules.stageFor(registration.rank());
			int degree = registration.learnDegree();
			if (stage > 0) {
				Optional<StationUpgradeTier> loom = StationUpgradeCatalog.all().stream()
						.filter(tier -> tier.station() == UpgradeStation.LOOM && tier.tier() == stage).findFirst();
				if (loom.isEmpty()) wrong.put(owner, registration.rank() + " needs Loom stage " + stage + ", which no upgrade builds");
				else if (loom.get().requiredDegree() > degree) {
					wrong.put(owner, "learned at Degree " + degree + " but its Loom stage " + stage + " opens only at Degree "
							+ loom.get().requiredDegree());
				}
			}
			for (String recipe : recipesFor.getOrDefault("hemomancy:" + memoryOf.get(owner), List.of())) {
				JsonObject json = recipeJson(recipe);
				int recipeDegree = json.has("required_degree") ? json.get("required_degree").getAsInt() : 0;
				if (recipeDegree > degree) {
					wrong.put(owner, recipe + " asks Degree " + recipeDegree + " at the Loom, past its learn Degree " + degree);
				}
			}
		}
		assertEquals(Map.of(), wrong);
	}

	@Test
	void theSchoolMovesSitAtTheDegreesTheirDesignsState() {
		Map<String, Registration> registry = registrations();
		Map<String, String> wrong = new TreeMap<>();
		DESIGN_DEGREE.forEach((id, degree) -> {
			Registration registration = registry.get(id);
			if (registration == null) wrong.put(id, "not registered");
			else if (registration.learnDegree() != degree) {
				wrong.put(id, registration.rank() + " is learned at Degree " + registration.learnDegree() + ", its design says " + degree);
			}
		});
		// Every school move registered is one the designs name here.
		schoolSlots().forEach((temperSlot, id) -> {
			if (!DESIGN_DEGREE.containsKey(id)) wrong.put(id, temperSlot + " is a school move no design row here names");
		});
		assertEquals(Map.of(), wrong);
	}

	@Test
	void everyTemperMeetsTheFrameworksDegreeTargets() {
		Map<String, Registration> registry = registrations();
		Map<String, String> school = schoolSlots();
		Map<String, String> plain = plainOwners();
		Map<String, String> wrong = new TreeMap<>();
		Map<String, Integer> targets = Map.of("LIGHT", 1, "GUARD", 3, "MOVE", 3);
		for (String temper : TEMPERS) {
			targets.forEach((slot, target) -> {
				String owner = school.get(temper + " " + slot);
				// Animus's light and movement are plain blood's own; any other Temper must register a school move.
				if (owner == null && temper.equals("ANIMUS") && !slot.equals("GUARD")) owner = plain.get(slot);
				if (owner == null) {
					wrong.put(temper + " " + slot, "no school move");
					return;
				}
				Registration registration = registry.get(owner);
				if (registration == null) wrong.put(temper + " " + slot, owner + " is not registered");
				else if (registration.learnDegree() > target) {
					wrong.put(temper + " " + slot, owner + " is learned at Degree " + registration.learnDegree() + ", past the target " + target);
				}
			});
		}
		assertEquals(Map.of(), wrong, "the framework: LIGHT learnable by Degree 1, GUARD and MOVE by Degree 3");
	}

	/** Every memory the moveset names, with why: plain blood, a school slot, a kit's slot, a gesture. */
	private static Map<String, String> movesetOwners() {
		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		Map<String, String> owners = new TreeMap<>();
		plainOwners().forEach((slot, id) -> owners.putIfAbsent(id, "plain blood's " + slot));
		schoolSlots().forEach((slot, id) -> owners.putIfAbsent(id, "school " + slot));
		Matcher owner = OWNER.matcher(init);
		while (owner.find()) owners.putIfAbsent(owner.group(1) != null ? owner.group(1) : owner.group(2), "a kit's slot");
		MovesetGestureInit.all().forEach((kit, rows) -> {
			owners.putIfAbsent(kit, "a kit");
			rows.forEach(row -> owners.putIfAbsent(row.ownerId(), "a gesture of " + kit));
		});
		Stream.concat(MovesetGestureInit.PLAIN_GUARD.stream(), MovesetGestureInit.PLAIN_MOVE.stream())
				.forEach(row -> owners.putIfAbsent(row.ownerId(), "a plain gesture"));
		assertTrue(owners.size() > 60, "too few moveset owners read: " + owners.size());
		return owners;
	}

	/** {@code "<TEMPER> <SLOT>"} to the school owner registered there. */
	private static Map<String, String> schoolSlots() {
		Map<String, String> slots = new TreeMap<>();
		chunks().forEach((id, body) -> {
			Matcher school = SCHOOL.matcher(body);
			if (school.find()) slots.put(school.group(1) + " " + school.group(2), id);
		});
		assertTrue(slots.size() >= 20, "too few school moves read from ManipulationInit: " + slots);
		return slots;
	}

	/** Plain blood's owners: the base slots ({@code LIGHT}, {@code HEAVY}, {@code GUARD}), the movement parts, and the rush as {@code MOVE}. */
	private static Map<String, String> plainOwners() {
		Map<String, String> plain = new LinkedHashMap<>();
		chunks().forEach((id, body) -> {
			if (BASE.matcher(body).find()) {
				for (String slot : List.of("LIGHT", "HEAVY", "GUARD")) {
					if (body.contains("MovesetSlot." + slot)) plain.put(slot, id);
				}
			}
			Matcher part = MOVE_PART.matcher(body);
			if (part.find()) {
				plain.put("MOVE " + part.group(1), id);
				if (part.group(1).equals("RUSH")) plain.put("MOVE", id);
			}
		});
		return plain;
	}

	/** Each registration's source, from its {@code MANIPS.register} to the next. */
	private static Map<String, String> chunks() {
		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		Map<String, String> chunks = new LinkedHashMap<>();
		Matcher registration = REGISTERED.matcher(init);
		List<Integer> starts = new ArrayList<>();
		List<String> ids = new ArrayList<>();
		while (registration.find()) {
			starts.add(registration.start());
			ids.add(registration.group(1));
		}
		for (int i = 0; i < ids.size(); i++) {
			int end = i + 1 < ids.size() ? starts.get(i + 1) : init.length();
			chunks.put(ids.get(i), init.substring(starts.get(i), end));
		}
		return chunks;
	}

	/** Every registration's rank and Degree floor, read from its call or, where it names none, from its class. */
	private static Map<String, Registration> registrations() {
		Map<String, Registration> registry = new TreeMap<>();
		Map<String, String> missing = new TreeMap<>();
		chunks().forEach((id, body) -> {
			Matcher rank = RANK.matcher(body);
			if (!rank.find()) {
				Matcher constructed = CONSTRUCTED.matcher(body);
				rank = RANK.matcher(constructed.find() ? classSource(constructed.group(1)) : "");
				if (!rank.find()) {
					missing.put(id, "no rank found in its registration or its class");
					return;
				}
			}
			Matcher floor = REQUIRED_DEGREE.matcher(body);
			int required = floor.find() ? Integer.parseInt(floor.group(1)) : 0;
			registry.put(id, new Registration(id, EnumManipulationRank.valueOf(rank.group(1)), required));
		});
		assertEquals(Map.of(), missing);
		return registry;
	}

	private static String classSource(String simpleName) {
		try (Stream<Path> files = Files.walk(RepoPaths.MAIN_JAVA)) {
			return files.filter(file -> file.getFileName().toString().equals(simpleName + ".java")).findFirst()
					.map(SourceAssertions::read).orElse("");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Manipulation id to the memory item that teaches it, from {@code ItemInit}. */
	private static Map<String, String> memoryItems() {
		String items = SourceAssertions.readMainJava("common/init/ItemInit.java");
		Map<String, String> memoryOf = new TreeMap<>();
		Matcher memory = MEMORY_ITEM.matcher(items);
		while (memory.find()) memoryOf.putIfAbsent(memory.group(2), memory.group(1));
		assertTrue(memoryOf.size() > 100, "too few memory items read from ItemInit: " + memoryOf.size());
		return memoryOf;
	}

	/** Each memory_weaving recipe's result to the recipe files that make it. */
	private static Map<String, List<String>> recipesByResult() {
		Map<String, List<String>> byResult = new TreeMap<>();
		try (Stream<Path> files = Files.list(RepoPaths.DATA.resolve("recipe/memory_weaving"))) {
			files.filter(file -> file.toString().endsWith(".json")).sorted().forEach(file -> {
				String name = file.getFileName().toString();
				JsonObject json = recipeJson(name);
				if (json.has("result")) {
					String result = json.get("result").isJsonObject()
							? json.getAsJsonObject("result").get("id").getAsString() : json.get("result").getAsString();
					byResult.computeIfAbsent(result, key -> new ArrayList<>()).add(name);
				}
			});
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return byResult;
	}

	private static JsonObject recipeJson(String fileName) {
		return JsonParser.parseString(SourceAssertions.read(RepoPaths.DATA.resolve("recipe/memory_weaving/" + fileName))).getAsJsonObject();
	}


	private static java.nio.file.Path recipe(String id) {
		return RepoPaths.DATA.resolve("recipe/memory_weaving/memory_" + id + ".json");
	}
}

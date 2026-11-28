package com.vincenthuto.hemomancy.architecture;

import com.vincenthuto.hemomancy.common.init.MovesetGestureInit;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetGesture;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blood moveset, stage 3, closing pass: every kit says how its slots are played, so the Staff Cradle, the radial and the
 * HUD show each family the way it plays. Each kit in {@code ManipulationInit} carries its own table from
 * {@link MovesetGestureInit}, every gesture names a registered memory of that family or that school, only in a slot the
 * kit fills, and the fan offers a variant choice only for a family whose play code reads the chosen variant.
 */
class MovesetGestureGuardrailTest {
	private static final Pattern REGISTRATION = Pattern.compile("MANIPS\\.register\\(\"([a-z0-9_]+)\"");
	private static final Pattern TEMPER = Pattern.compile("EnumBloodTemper\\.([A-Z]+)");
	private static final Pattern OFFERS = Pattern.compile("\\.offers\\(\"([a-z0-9_]+)\"\\)");

	/** Each registration's text in ManipulationInit, from its {@code MANIPS.register} to the next. */
	private static Map<String, String> registrations() {
		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		Map<String, String> blocks = new LinkedHashMap<>();
		Matcher matcher = REGISTRATION.matcher(init);
		String id = null;
		int start = 0;
		while (matcher.find()) {
			if (id != null) blocks.put(id, init.substring(start, matcher.start()));
			id = matcher.group(1);
			start = matcher.start();
		}
		if (id != null) blocks.put(id, init.substring(start));
		assertTrue(blocks.size() > 100, "too few registrations read from ManipulationInit: " + blocks.size());
		return blocks;
	}

	private static boolean hasKit(String block) {
		return block.contains(".setKit(");
	}

	private static String temper(String block) {
		Matcher matcher = TEMPER.matcher(block);
		return matcher.find() ? matcher.group(1) : null;
	}

	@Test
	void everyKitCarriesItsOwnGestureTable() {
		Map<String, String> blocks = registrations();
		TreeSet<String> kits = new TreeSet<>();
		Map<String, String> wrong = new TreeMap<>();
		blocks.forEach((id, block) -> {
			if (!hasKit(block)) return;
			kits.add(id);
			boolean carries = block.contains(".gestures(MovesetGestureInit.of(\"" + id + "\"))") || block.contains("lashKit(\"" + id + "\"");
			if (!carries) wrong.put(id, "its kit does not carry MovesetGestureInit.of(\"" + id + "\")");
			if (MovesetGestureInit.of(id).isEmpty()) wrong.put(id, "no gesture table");
		});
		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		SourceAssertions.assertContains("a lash kit carries its own table", init, ".gestures(MovesetGestureInit.of(id)).build()");
		assertTrue(kits.size() >= 40, "too few kits read from ManipulationInit: " + kits);
		assertEquals(Map.of(), wrong, "give every kit its gesture table");
		assertEquals(kits, new TreeSet<>(MovesetGestureInit.all().keySet()), "a gesture table for a memory with no kit, or a kit with none");
	}

	@Test
	void everyGestureNamesAMemoryOfItsFamilyOrItsSchool() {
		Map<String, String> blocks = registrations();
		Map<String, String> wrong = new TreeMap<>();
		MovesetGestureInit.all().forEach((kit, rows) -> {
			String kitBlock = blocks.get(kit);
			if (kitBlock == null) {
				wrong.put(kit, "not registered");
				return;
			}
			TreeSet<String> offers = new TreeSet<>();
			Matcher offered = OFFERS.matcher(kitBlock);
			while (offered.find()) offers.add(offered.group(1));
			for (MovesetGesture row : rows) {
				String owner = row.ownerId();
				String ownerBlock = blocks.get(owner);
				if (ownerBlock == null) {
					wrong.put(kit + " " + row.gesture(), owner + " is not registered");
					continue;
				}
				boolean own = owner.equals(kit);
				boolean family = ManipulationFamilyRegistry.family(kit).isPresent()
						&& ManipulationFamilyRegistry.baselineId(kit).equals(ManipulationFamilyRegistry.baselineId(owner));
				boolean school = temper(kitBlock) != null && temper(kitBlock).equals(temper(ownerBlock));
				if (!own && !family && !offers.contains(owner) && !school) {
					wrong.put(kit + " " + row.gesture(), owner + " is neither of its family nor of its school");
				}
			}
		});
		assertEquals(Map.of(), wrong, "a gesture is answered by a memory of the kit's own family or school");
	}

	@Test
	void aGestureIsDeclaredOnlyForASlotItsKitFills() {
		Map<String, String> blocks = registrations();
		Map<String, String> wrong = new TreeMap<>();
		MovesetGestureInit.all().forEach((kit, rows) -> {
			String block = blocks.getOrDefault(kit, "");
			boolean lash = block.contains("lashKit(\"" + kit + "\"");
			for (MovesetGesture row : rows) {
				boolean fills = switch (row.slot()) {
					case LIGHT -> lash || block.contains(".light(");
					case HEAVY -> lash || block.contains(".heavy(\"");
					case GUARD -> block.contains(".guard(\"");
					case MOVE -> block.contains(".move(");
				};
				if (!fills) wrong.put(kit + " " + row.slot(), "its kit has no move in that slot");
			}
		});
		assertEquals(Map.of(), wrong, "declare gestures only where the kit has a move");
	}

	@Test
	void plainBloodsGesturesAreItsBaseOwners() {
		Map<String, String> blocks = registrations();
		Map<String, String> wrong = new TreeMap<>();
		for (List<MovesetGesture> rows : List.of(MovesetGestureInit.PLAIN_GUARD, MovesetGestureInit.PLAIN_MOVE)) {
			for (MovesetGesture row : rows) {
				String block = blocks.get(row.ownerId());
				boolean base = block != null && (block.contains("base(new") || block.contains("move(MovePart."));
				if (!base) wrong.put(row.ownerId(), "not one of plain blood's base or movement owners");
			}
		}
		assertTrue(MovesetGestureInit.PLAIN_GUARD.stream().allMatch(row -> row.slot() == MovesetSlot.GUARD));
		assertTrue(MovesetGestureInit.PLAIN_MOVE.stream().allMatch(row -> row.slot() == MovesetSlot.MOVE));
		assertEquals(Map.of(), wrong);
	}

	/**
	 * A family's chosen variant changes play only where the play code reads it; those families, and no others, are the
	 * fan's choices: a reader of the variant outside the moveset, the attachment and the payloads is one of these, and
	 * each is declared a choice in ManipulationInit ({@code chosen(...)} on a form, an offer on its kit, or a form kit).
	 */
	@Test
	void theFanOffersAChoiceOnlyWhereThePlayCodeReadsTheVariant() throws IOException {
		Map<String, String> readers = Map.of(
				"common/manipulation/animus/AvatarManifestationManager.java", "summon_avatar",
				"common/manipulation/ferric/NeedleVolleySculpting.java", "blood_needle",
				"common/manipulation/mortem/HungerDrawSculpting.java", "insatiable_hunger");
		TreeSet<String> found = new TreeSet<>();
		Path common = RepoPaths.MAIN_JAVA.resolve("common");
		try (Stream<Path> files = Files.walk(common)) {
			for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				String display = RepoPaths.MAIN_JAVA.relativize(file).toString().replace('\\', '/');
				if (display.startsWith("common/manipulation/moveset/") || display.startsWith("common/capability/")
						|| display.startsWith("common/network/")) continue;
				String text = SourceAssertions.read(file);
				if (text.contains("Moveset.variant(") || text.contains("getFamilyVariant(")) found.add(display);
			}
		}
		assertEquals(new TreeSet<>(readers.keySet()), found,
				"a new reader of the chosen variant: list it here and declare its form a choice in ManipulationInit");
		Map<String, String> blocks = registrations();
		Map<String, String> undeclared = new TreeMap<>();
		for (String family : readers.values()) {
			boolean offers = blocks.get(family).contains(".offers(\"");
			boolean chosenForm = ManipulationFamilyRegistry.family(family).orElseThrow().forms().stream()
					.anyMatch(form -> blocks.get(form.id()).contains("chosen(new"));
			if (!offers && !chosenForm) undeclared.put(family, "its play code reads the variant, but no form is a choice");
		}
		assertEquals(Map.of(), undeclared);
		// Blood Binding's forms answer through their own kits, which is a choice by itself.
		for (String form : List.of("lingering_blood_binding", "chain_blood_binding", "blood_lattice")) {
			assertTrue(hasKit(blocks.get(form)), form + " lost its kit: Blood Binding's variant would change nothing");
		}
	}
}

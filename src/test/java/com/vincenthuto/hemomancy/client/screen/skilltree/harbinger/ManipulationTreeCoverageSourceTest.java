package com.vincenthuto.hemomancy.client.screen.skilltree.harbinger;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class ManipulationTreeCoverageSourceTest {
	private static final Pattern MANIP_REGISTER =
			Pattern.compile("MANIPS\\.register\\(\"([^\"]+)\"");
	private static final Pattern TREE_REGISTER =
			Pattern.compile("\\bregister\\(\"([^\"]+)\"");
	private static final Pattern FAMILY_FORM =
			Pattern.compile("\\bform\\(\"([^\"]+)\"");
	private static final Pattern TREE_REGISTER_LINE =
			Pattern.compile("\\bregister\\(\"([^\"]+)\",\\s*([^,]+),\\s*([^,\\)]+)"
					+ "(?:,\\s*((?:\"[^\"]+\"\\s*,?\\s*)*))?\\)(.*?);", Pattern.DOTALL);
	private static final Pattern LAYOUT_TEMPER_CALL =
			Pattern.compile("\\.setLayoutTemper\\(([^)]+)\\)");
	private static final Pattern SOFT_PARENTS_CALL =
			Pattern.compile("\\.setSoftParents\\((.*?)\\)");
	private static final Pattern STAFF_FORM_TEMPER =
			Pattern.compile("new StaffWeaponFormManip\\(\"([^\"]+)\".*?EnumBloodTemper\\.([A-Z]+)",
					Pattern.DOTALL);
	private static final Pattern QUOTED_TEXT = Pattern.compile("\"([^\"]+)\"");
	private static final Map<String, String> LIVING_WEAPON_TEMPERS = Map.of(
			"conjure_blade", "ANIMUS",
			"conjure_axe", "FERRIC",
			"conjure_spear", "LUX",
			"conjure_claws", "TENEBRIS",
			"conjure_crossbow", "DUCTILIS",
			"conjure_torch", "FLAMMEUS",
			"conjure_flail", "CONGEATIO",
			"conjure_sickle", "MORTEM"
	);
	private static final Map<String, List<String>> LIVING_WEAPON_TREE_PARENTS = Map.of(
			"conjure_blade", List.of("vital_effusion", "blood_binding"),
			"conjure_axe", List.of("iron_retort"),
			"conjure_spear", List.of("hematic_flare"),
			"conjure_claws", List.of("void_shroud"),
			"conjure_crossbow", List.of("hemolymphal_pulse"),
			"conjure_torch", List.of("crimson_flame_conjuration"),
			"conjure_flail", List.of("glacial_rampart")
	);
	private static final List<String> LIVING_WEAPON_FORMS = List.of(
			"conjure_blade",
			"conjure_axe",
			"conjure_spear",
			"conjure_claws",
			"conjure_crossbow",
			"conjure_torch",
			"conjure_flail"
	);
	private static final Set<String> NON_TREE_MANIPULATIONS = Set.of(
			"hemosynthesis", "blood_lamp", "crimson_harvest", "sanguine_excavation", "vital_reservoir",
			"conjure_sickle", "ferric_resonance", "glacial_bastion", "blood_eclipse_mantle",
			"crimson_sight", "glacial_circulation", "ferric_transmutation", "vigil_of_glass",
			"hematic_ballast", "summon_thrall", "venous_travel", "thread_ripper",
			// The Whalesong Scrimshaw's form: the seated charm gives it and nobody learns it, so it is on no tree.
			"conjure_harpoon");
	/** Forms whose registered Temper is a placeholder: they take the Cradle Temper, so they share no Temper slot. */
	private static final Set<String> CRADLE_TEMPER_FORMS = Set.of("conjure_harpoon");

	private ManipulationTreeCoverageSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String manipInit = read("src/main/java/com/vincenthuto/hemomancy/common/init/ManipulationInit.java");
		String treeInit = read("src/main/java/com/vincenthuto/hemomancy/common/init/ManipulationTreeInit.java");
		String familyRegistry = read("src/main/java/com/vincenthuto/hemomancy/common/manipulation/family/ManipulationFamilyRegistry.java");

		Set<String> registeredManips = extract(MANIP_REGISTER, manipInit);
		Set<String> treeNodes = extract(TREE_REGISTER, treeInit);
		Set<String> familyForms = extract(FAMILY_FORM, familyRegistry);

		List<String> missingNodes = new ArrayList<>();
		for (String manip : registeredManips) {
			if (!treeNodes.contains(manip) && !NON_TREE_MANIPULATIONS.contains(manip)
					&& !familyForms.contains(manip)) {
				missingNodes.add(manip);
			}
		}

		if (!missingNodes.isEmpty()) {
			throw new AssertionError("Manipulation tree is missing nodes for " + missingNodes);
		}

		List<String> duplicateNodes = duplicates(TREE_REGISTER, treeInit);
		if (!duplicateNodes.isEmpty()) {
			throw new AssertionError("Manipulation tree has duplicate nodes for " + duplicateNodes);
		}

		Map<String, TreeNode> nodes = treeNodesByName(treeInit);
		assertLivingWeaponFormsBranchFromStaff(nodes);
		assertLivingWeaponFormsHaveDistinctTempers(manipInit);
	}

	private static Set<String> extract(Pattern pattern, String text) {
		Matcher matcher = pattern.matcher(text);
		Set<String> values = new LinkedHashSet<>();
		while (matcher.find()) {
			values.add(matcher.group(1));
		}
		return values;
	}

	private static List<String> duplicates(Pattern pattern, String text) {
		Matcher matcher = pattern.matcher(text);
		Set<String> seen = new LinkedHashSet<>();
		List<String> duplicates = new ArrayList<>();
		while (matcher.find()) {
			String value = matcher.group(1);
			if (!seen.add(value)) {
				duplicates.add(value);
			}
		}
		return duplicates;
	}

	private static Map<String, TreeNode> treeNodesByName(String text) {
		Map<String, TreeNode> nodes = new java.util.LinkedHashMap<>();
		Matcher matcher = TREE_REGISTER_LINE.matcher(text);
		while (matcher.find()) {
			String name = matcher.group(1);
			String y = matcher.group(3).trim();
			String parentsText = matcher.group(4);
			String chainText = matcher.group(5);
			String layoutTemper = captureFirst(LAYOUT_TEMPER_CALL, chainText);
			List<String> parents = quotedValues(parentsText);
			List<String> softParents = quotedValues(captureFirst(SOFT_PARENTS_CALL, chainText));
			nodes.put(name, new TreeNode(y, parents, softParents, layoutTemper));
		}
		return nodes;
	}

	private static String captureFirst(Pattern pattern, String text) {
		if (text == null) {
			return null;
		}
		Matcher matcher = pattern.matcher(text);
		return matcher.find() ? matcher.group(1) : null;
	}

	private static List<String> quotedValues(String text) {
		List<String> values = new ArrayList<>();
		if (text == null) {
			return values;
		}
		Matcher quoted = QUOTED_TEXT.matcher(text);
		while (quoted.find()) {
			values.add(quoted.group(1));
		}
		return values;
	}

	private static void assertLivingWeaponFormsBranchFromStaff(Map<String, TreeNode> nodes) {
		TreeNode staff = require(nodes, "conjure_staff");
		for (String form : LIVING_WEAPON_FORMS) {
			if (staff.parents().contains(form)) {
				throw new AssertionError("conjure_staff should not depend on living weapon form " + form);
			}
		}

		for (String form : LIVING_WEAPON_FORMS) {
			TreeNode node = require(nodes, form);
			List<String> expectedTreeParents = LIVING_WEAPON_TREE_PARENTS.get(form);
			if (!node.parents().equals(expectedTreeParents)) {
				throw new AssertionError(form + " should branch in its own temper tree from "
						+ expectedTreeParents + ", found " + node.parents());
			}
			if (node.parents().contains("conjure_staff")) {
				throw new AssertionError(form + " should not use conjure_staff as a hard tree parent");
			}
			if (!node.softParents().equals(List.of("conjure_staff"))) {
				throw new AssertionError(form + " should use conjure_staff as a soft parent, found "
						+ node.softParents());
			}
			if (node.layoutTemper() != null) {
				throw new AssertionError(form + " should use its gameplay temper for tree placement");
			}
		}
	}

	private static void assertLivingWeaponFormsHaveDistinctTempers(String manipInit) {
		Map<String, String> actual = new java.util.LinkedHashMap<>();
		Matcher matcher = STAFF_FORM_TEMPER.matcher(manipInit);
		while (matcher.find()) {
			if (CRADLE_TEMPER_FORMS.contains(matcher.group(1))) continue;
			actual.put(matcher.group(1), matcher.group(2));
		}
		for (Map.Entry<String, String> expected : LIVING_WEAPON_TEMPERS.entrySet()) {
			String actualTemper = actual.get(expected.getKey());
			if (!expected.getValue().equals(actualTemper)) {
				throw new AssertionError(expected.getKey() + " should be " + expected.getValue()
						+ ", found " + actualTemper);
			}
		}
		if (new LinkedHashSet<>(actual.values()).size() != LIVING_WEAPON_TEMPERS.size()) {
			throw new AssertionError("Living weapon forms should each use a different temper, found " + actual);
		}
	}

	private static TreeNode require(Map<String, TreeNode> nodes, String name) {
		TreeNode node = nodes.get(name);
		if (node == null) {
			throw new AssertionError("Missing tree node " + name);
		}
		return node;
	}

	private record TreeNode(String y, List<String> parents, List<String> softParents, String layoutTemper) {
	}
}

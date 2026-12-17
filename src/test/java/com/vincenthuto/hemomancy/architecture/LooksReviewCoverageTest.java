package com.vincenthuto.hemomancy.architecture;

import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The manipulation looks pass (2026-12-07, plan Task G2): every look a school's brief ({@code docs/looks/<school>.md})
 * puts in scope has a shot in the looks review client, so a builder can always see its before and after. A look is a
 * numbered section of the brief's looks ({@code ### 5.3 ...}, Congeatio's {@code ### P1.} and {@code ### W4.}); a shot
 * names its section in its school's scene ({@code look("5.3", ...)} or {@code .also("5.3")} in
 * {@code Looks<School>Scene}). No scene row may name a section its brief does not have, so a renumbered brief is caught.
 */
class LooksReviewCoverageTest {
	private static final List<String> SCHOOLS = List.of("plain", "animus", "flammeus", "ductilis", "lux", "mortem", "congeatio",
			"ferric", "tenebris");
	/** A look section's heading: {@code ### 5.12 } or {@code ### P1. } / {@code ### W17. }. */
	private static final Pattern SECTION = Pattern.compile("(?m)^### ((?:\\d+\\.\\d+)|(?:[PW]\\d+))[. ]");
	/** A row: {@code look("5.3", <id>)}, the id quoted or built by a helper. */
	private static final Pattern ROW = Pattern.compile("\\blook\\(\\s*\"([^\"]+)\"\\s*,");
	private static final Pattern ALSO = Pattern.compile("\\.also\\(([^)]*)\\)");
	private static final Pattern QUOTED = Pattern.compile("\"([^\"]+)\"");
	/** Numbered sections that are not a look of their own, and why. */
	private static final Map<String, String> NOT_LOOKS = Map.of(
			"ferric 5.0", "the cues the looks need: a list of common-side cue edits, no look",
			"animus 5.16", "the plain kit under Animus: LooksPlainScene's plain-kit looks are fired again with Animus set");

	@Test
	void everyLookInScopeHasAShot() {
		List<String> missing = new ArrayList<>();
		for (String school : SCHOOLS) {
			Set<String> covered = covered(school);
			for (String section : sections(school)) {
				if (NOT_LOOKS.containsKey(school + " " + section)) continue;
				if (!covered.contains(section)) missing.add(school + " " + section);
			}
		}
		assertEquals(List.of(), missing, "give each look a row in its school's Looks<School>Scene: look(\"<section>\", \"<id>\")");
	}

	@Test
	void noShotNamesASectionItsBriefLacks() {
		List<String> stale = new ArrayList<>();
		for (String school : SCHOOLS) {
			Set<String> sections = sections(school);
			for (String section : covered(school)) if (!sections.contains(section)) stale.add(school + " " + section);
		}
		assertEquals(List.of(), stale, "a scene row names a section its brief does not have");
	}

	@Test
	void thePlainKitStandsInForAnimusFiveSixteen() {
		String plain = scene("plain");
		assertTrue(plain.contains(".plainKit()"), "the plain kit's looks are fired again with Animus set (animus 5.16)");
		String client = SourceAssertions.read(RepoPaths.GAMETEST_JAVA.resolve("gametest/LooksClientReview.java"));
		assertTrue(client.contains("Variant.ANIMUS ? \"animus\""), "the Animus firing of a plain-kit look lands in the Animus folder");
	}

	@Test
	void everyBriefHasLooks() {
		for (String school : SCHOOLS) assertFalse(sections(school).isEmpty(), school + " brief has no look sections");
	}

	private static Set<String> sections(String school) {
		String brief = SourceAssertions.read("docs/looks/" + school + ".md");
		Set<String> found = new TreeSet<>();
		Matcher matcher = SECTION.matcher(brief);
		while (matcher.find()) found.add(matcher.group(1));
		return found;
	}

	private static Set<String> covered(String school) {
		String scene = scene(school);
		Set<String> found = new LinkedHashSet<>();
		Matcher rows = ROW.matcher(scene);
		while (rows.find()) found.add(rows.group(1));
		Matcher also = ALSO.matcher(scene);
		while (also.find()) {
			Matcher quoted = QUOTED.matcher(also.group(1));
			while (quoted.find()) found.add(quoted.group(1));
		}
		return found;
	}

	private static String scene(String school) {
		String name = "Looks" + Character.toUpperCase(school.charAt(0)) + school.substring(1) + "Scene";
		return SourceAssertions.read(RepoPaths.GAMETEST_JAVA.resolve("gametest/" + name + ".java"));
	}
}

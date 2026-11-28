package com.vincenthuto.hemomancy.architecture;

import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Source-text checks belong to the architecture guardrails; behaviour belongs in unit, data or GameTests (the
 * source-pin audit of 2026-11-28, docs/audits/2026-11-28-source-pin-tests). Outside {@code architecture/} and
 * {@code support/}, a test that names a mod source file is listed in
 * {@code architecture/source-pin-allow-list.txt} with an exact count of its source reads: lower a count when a read
 * leaves, and never add a file or raise a count.
 */
class SourcePinRatchetTest {
	private static final String ALLOW_LIST = "src/test/resources/architecture/source-pin-allow-list.txt";
	/** A string literal naming a source file or source root, or a shared helper that reads mod source. */
	private static final Pattern SOURCE_READ = Pattern.compile(
			"\"[^\"\\n]*(?:\\.java|src/main/java|src/gameTest/java)[^\"\\n]*\"|\\b(?:readMainJava|mainJava|readDialogueRoutes)\\s*\\(");

	@Test
	void sourceReadsOutsideTheGuardrailsOnlyGoDown() throws Exception {
		Map<String, Integer> allowed = new TreeMap<>();
		for (String line : SourceAssertions.read(ALLOW_LIST).split("\n")) {
			line = line.strip();
			if (line.isEmpty() || line.startsWith("#")) continue;
			String[] parts = line.split("\t");
			allowed.put(parts[1], Integer.parseInt(parts[0]));
		}
		Path architecture = RepoPaths.TEST_JAVA.resolve("architecture");
		Path support = RepoPaths.TEST_JAVA.resolve("support");
		Map<String, Integer> found = new TreeMap<>();
		try (Stream<Path> files = Files.walk(RepoPaths.TEST_JAVA)) {
			for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				if (file.startsWith(architecture) || file.startsWith(support)) continue;
				Matcher matcher = SOURCE_READ.matcher(SourceAssertions.read(file));
				int count = 0;
				while (matcher.find()) count++;
				if (count > 0) found.put(RepoPaths.display(file), count);
			}
		}
		List<String> drift = new ArrayList<>();
		for (var entry : found.entrySet()) {
			Integer limit = allowed.get(entry.getKey());
			if (limit == null) drift.add(entry.getKey() + ": " + entry.getValue() + " source reads in a file not on the list");
			else if (!limit.equals(entry.getValue())) drift.add(entry.getKey() + ": listed " + limit + ", found " + entry.getValue());
		}
		for (String listed : allowed.keySet()) {
			if (!found.containsKey(listed)) drift.add(listed + ": listed but clean now; remove the row");
		}
		assertEquals(List.of(), drift,
				"test behaviour, not source text (or put a real rule in architecture/), then update the allow-list row");
	}
}

package com.vincenthuto.hemomancy.architecture;

import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ground blood, stage 2: the waking engine ({@code common/world/ground/sympathy}) names no Temper and no manipulation, as
 * the moveset names none; each school's three woken reactions are registered with {@code SympathyReactions.register}
 * from {@code ManipulationInit} only, and so (stage 3) is a turned pool's {@code TurnedHost}.
 */
class SympathyGuardrailTest {
	private static final Path SYMPATHY = RepoPaths.MAIN_JAVA.resolve("common/world/ground/sympathy");
	private static final String MANIPULATION_INIT = "src/main/java/com/vincenthuto/hemomancy/common/init/ManipulationInit.java";
	private static final Pattern REGISTERED = Pattern.compile("MANIPS\\.register\\(\"([a-z_]+)\"");
	/** A school package's class, or a memory's class, named anywhere in the engine. */
	private static final Pattern MANIPULATION_CLASS = Pattern.compile(
			"common\\.manipulation\\.(?:animus|congeatio|ductilis|ferric|flammeus|lux|mortem|tenebris|saint|stillarts)\\.\\w+"
					+ "|common\\.manipulation\\.\\w+Manip\\b|common\\.manipulation\\.HematicCommand\\w*|instanceof \\w+Manip\\b");

	@Test
	void theEngineNamesNoTemper() throws IOException {
		List<Path> files = javaFiles(SYMPATHY);
		assertFalse(files.isEmpty(), "the sympathy package was not found");
		TreeSet<String> naming = new TreeSet<>();
		for (Path file : files) {
			if (Pattern.compile("EnumBloodTemper\\.[A-Z]+").matcher(SourceAssertions.read(file)).find()) {
				naming.add(RepoPaths.display(file));
			}
		}
		assertEquals(new TreeSet<>(), naming, "the waking engine names no Temper; a school's reactions live in its own package");
	}

	@Test
	void theEngineNamesNoManipulation() throws IOException {
		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		TreeSet<String> ids = new TreeSet<>();
		Matcher registered = REGISTERED.matcher(init);
		while (registered.find()) ids.add(registered.group(1));
		assertFalse(ids.isEmpty(), "no registered manipulation was read from ManipulationInit");
		TreeSet<String> naming = new TreeSet<>();
		for (Path file : javaFiles(SYMPATHY)) {
			String text = SourceAssertions.read(file);
			boolean handle = Pattern.compile("ManipulationInit\\.[a-z][a-z_]*\\b").matcher(text).find();
			boolean literal = ids.stream().anyMatch(id -> text.contains("\"" + id + "\""));
			if (handle || literal || MANIPULATION_CLASS.matcher(text).find()) naming.add(RepoPaths.display(file));
		}
		assertEquals(new TreeSet<>(), naming, "the waking engine names no manipulation; register a school's reactions instead");
	}

	@Test
	void reactionsAreRegisteredOnlyInManipulationInit() throws IOException {
		TreeSet<String> registrars = new TreeSet<>();
		for (Path file : javaFiles(RepoPaths.MAIN_JAVA)) {
			if (SourceAssertions.read(file).contains("SympathyReactions.register(")) registrars.add(RepoPaths.display(file));
		}
		assertTrue(Set.of(MANIPULATION_INIT).containsAll(registrars),
				"register a school's woken reactions in ManipulationInit only: " + registrars);
	}

	/** Stage 3: a turned pool's host ({@code SympathyReactions.host(temper, host)}) is registered beside the reactions. */
	@Test
	void hostsAreRegisteredOnlyInManipulationInit() throws IOException {
		TreeSet<String> registrars = new TreeSet<>();
		for (Path file : javaFiles(RepoPaths.MAIN_JAVA)) {
			if (registersHost(SourceAssertions.read(file))) registrars.add(RepoPaths.display(file));
		}
		assertTrue(Set.of(MANIPULATION_INIT).containsAll(registrars),
				"register a school's turned-pool host in ManipulationInit only: " + registrars);
	}

	/** Whether {@code text} calls {@code SympathyReactions.host} with two arguments (a registration, not the one-argument read). */
	private static boolean registersHost(String text) {
		String call = "SympathyReactions.host(";
		for (int at = text.indexOf(call); at >= 0; at = text.indexOf(call, at + 1)) {
			int depth = 0;
			for (int i = at + call.length(); i < text.length(); i++) {
				char c = text.charAt(i);
				if (c == '(') depth++;
				else if (c == ')' && depth-- == 0) break;
				else if (c == ',' && depth == 0) return true;
			}
		}
		return false;
	}

	private static List<Path> javaFiles(Path root) throws IOException {
		try (var files = Files.walk(root)) {
			return files.filter(path -> path.toString().endsWith(".java")).sorted().toList();
		}
	}
}

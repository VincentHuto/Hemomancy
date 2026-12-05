package com.vincenthuto.hemomancy.architecture;

import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Weapon arts (2026-11-30): a weapon on weapon arts swings only through it, so the old client-only stroke tables never
 * name it; and the weapon-art package stays a plain melee layer that names no manipulation, Temper or blood moveset
 * class (the Living forms keep their guard, movement and flick in the moveset, which weapon arts never calls).
 */
class WeaponArtGuardrailTest {
	private static final Pattern IMPLEMENTS = Pattern.compile("class (\\w+)[^{]*implements[^{]*\\bWeaponArtItem\\b");
	private static final List<String> OLD_STROKES = List.of("client/player/LivingWeaponPlayerPose.java",
			"client/player/PlayerAnimationRegistry.java");
	/** Emptied by stage 3 (2026-12-04) and deleted: the Unstained strokes and the client-only combo count. */
	private static final List<String> RETIRED = List.of("client/player/UnstainedWeaponPlayerPose.java",
			"client/player/SwingComboTracker.java");
	/** The weapon-art package may name the strict targeting rule and nothing else of the blood systems. */
	private static final Pattern BLOOD_SYSTEMS = Pattern.compile(
			"\\.manipulation\\.(?!ManipulationCombatHelper\\b)|EnumBloodTemper|\\bMoveset\\w*\\b|ManipulationInit");

	@Test
	void theRetiredStrokeCodeStaysGone() {
		for (String file : RETIRED) {
			assertEquals(false, Files.exists(RepoPaths.MAIN_JAVA.resolve(file)), file + " came back; swings are weapon arts");
		}
		assertEquals(false, SourceAssertions.readMainJava("client/player/PlayerAnimationRegistry.java")
				.contains("unstained_weapon_swing"), "the Unstained weapons pose through weapon_art");
	}

	@Test
	void theOldStrokeTablesNameNoWeaponArtItem() throws IOException {
		List<String> weapons = new ArrayList<>();
		try (Stream<Path> files = Files.walk(RepoPaths.MAIN_JAVA)) {
			for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				Matcher matcher = IMPLEMENTS.matcher(SourceAssertions.read(file));
				if (matcher.find()) weapons.add(matcher.group(1));
			}
		}
		List<String> found = new ArrayList<>();
		for (String table : OLD_STROKES) {
			String source = SourceAssertions.readMainJava(table);
			for (String weapon : weapons) {
				if (Pattern.compile("\\b" + weapon + "\\b").matcher(source).find()) found.add(table + " names " + weapon);
			}
		}
		assertEquals(List.of(), found, "a weapon-art weapon swings only through weapon arts; drop it from the old strokes");
	}

	@Test
	void theWeaponArtPackageNamesNoBloodSystem() throws IOException {
		List<String> found = new ArrayList<>();
		try (Stream<Path> files = Files.list(RepoPaths.mainJava("common/item/weaponart"))) {
			for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				Matcher matcher = BLOOD_SYSTEMS.matcher(SourceAssertions.read(file));
				while (matcher.find()) found.add(file.getFileName() + ": " + matcher.group());
			}
		}
		assertEquals(List.of(), found, "weapon arts is a melee layer; the moveset, Tempers and manipulations stay out of it");
	}
}

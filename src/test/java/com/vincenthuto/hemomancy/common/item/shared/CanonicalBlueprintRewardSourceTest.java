package com.vincenthuto.hemomancy.common.item.shared;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class CanonicalBlueprintRewardSourceTest {

	@Test
	void noGameplayDataIssuesLegacyBlueprintRegistryIds() throws Exception {
		Path dataRoot = Path.of("src/main/resources/data");
		List<Path> offenders;
		try (var files = Files.walk(dataRoot)) {
			offenders = files.filter(Files::isRegularFile)
					.filter(path -> path.toString().endsWith(".json") || path.toString().endsWith(".mcfunction"))
					.filter(path -> {
						try {
							String text = Files.readString(path);
							return text.contains("hemomancy:rite_hint")
									|| text.contains("hemomancy:blood_structure_hint");
						} catch (Exception exception) {
							throw new RuntimeException(exception);
						}
					}).toList();
		}
		assertTrue(offenders.isEmpty(), "Legacy blueprint rewards found in: " + offenders);
	}
}

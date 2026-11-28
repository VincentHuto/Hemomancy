package com.vincenthuto.hemomancy.common.block;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

public final class LivingWorkshopResourceTest {
	private static final Path RESOURCES = Path.of("src/main/resources");

	private LivingWorkshopResourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String lantern = readResource("data/hemomancy/recipe/cardinal_rite/working/mycelial_lantern.json");
		String tap = readResource("data/hemomancy/recipe/gourdvine_tap.json");
		String salve = readResource("data/hemomancy/recipe/sanguine_salve.json");
		String poultice = readResource("data/hemomancy/recipe/vascular_poultice.json");
		String language = readResource("assets/hemomancy/lang/en_us.json");

		assertContains("Lantern authoritative Degree-3 gate", lantern, "\"required_degree\": 3");
		assertContains("Tap uses Hemomancy flora", tap, "hemomancy:infested_wood");
		assertContains("Tap uses field reagent", tap, "hemomancy:foul_paste");
		assertContains("Salve uses Bleeding Bulb", salve, "hemomancy:bleeding_bulb");
		assertContains("Poultice no longer duplicates the Salve", poultice, "\"count\": 1");
		assertContains("all brewing outcomes are taught", language, "Umbral turns Night Vision into Invisibility");
		assertContains("First Culture guidance names cost (CB-13)", language, "150 blood over 2,400 ticks");
	}

	private static String readResource(String relative) throws IOException {
		return Files.readString(RESOURCES.resolve(relative));
	}
}

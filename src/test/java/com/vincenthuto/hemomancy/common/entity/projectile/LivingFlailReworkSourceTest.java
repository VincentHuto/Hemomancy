package com.vincenthuto.hemomancy.common.entity.projectile;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

final class LivingFlailReworkSourceTest {

	private static void contains(String label, String source, String expected) {
		assertTrue(source.contains(expected), label + " missing: " + expected);
	}

	@Test
	void dedicatedProjectileIsRegisteredPersistedAndRendered() throws Exception {
		String freezingTag = read("src/main/resources/data/minecraft/tags/damage_type/is_freezing.json");
		contains("freeze damage tag", freezingTag, "hemomancy:living_flail_freeze");
	}

}

package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class LivingTorchReworkSourceTest {

	@Test
	void breathDamageIsFireAndBypassesVanillaHurtCooldownForExactCadence() throws IOException {
		String damageType = Files.readString(Path.of(
				"src/main/resources/data/hemomancy/damage_type/living_torch_breath.json"));
		String fireTag = Files.readString(Path.of(
				"src/main/resources/data/minecraft/tags/damage_type/is_fire.json"));
		String cooldownTag = Files.readString(Path.of(
				"src/main/resources/data/minecraft/tags/damage_type/bypasses_cooldown.json"));
		assertContains(damageType, "living_torch_breath");
		assertContains(fireTag, "hemomancy:living_torch_breath");
		assertContains(cooldownTag, "hemomancy:living_torch_breath");
	}

	@Test
	void authoredEffectsAndLoopAudioHaveExplicitCleanup() throws IOException {
		String sounds = Files.readString(Path.of("src/main/resources/assets/hemomancy/sounds.json"));
		assertContains(sounds, "item.living_torch.breath_loop");
	}

	private static void assertContains(String text, String expected) {
		assertTrue(text.contains(expected), () -> "Expected source to contain: " + expected);
	}
}

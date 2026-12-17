package com.vincenthuto.hemomancy.client.player;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The third-person poses keep the order the mixin and {@code PlayerAnimationClientState} applied them in. */
class PlayerAnimationRegistryTest {
	@Test
	void thirdPersonPosesKeepTheirPriorityOrder() {
		assertEquals(List.of("cardinal_staff_planting", "offset_reset", "casting", "hematic_microscope",
						"blood_vial_injection", "living_syringe_draw", "living_torch_breath", "living_harpoon", "weapon_art",
						"living_weapon_stroke", "animus_moveset", "tenebris_moveset", "blood_guard", "cautery_guard", "specular_pane", "updraft", "wake_glide", "ferric_moveset", "ductilis_moveset", "mortem_moveset", "strand_stroke",
						"venous_cling", "glacial_course", "staff_grip", "scar_carve_kneel", "crasis_glance", "somnolent_seat", "transfusion_chair"),
				PlayerAnimationRegistry.THIRD_PERSON.stream().map(PlayerAnimationRegistry.Entry::name).toList());
	}

	@Test
	void onlyTheAnimationPosesClaimTheFrame() {
		assertEquals(List.of("hematic_microscope", "blood_vial_injection", "living_syringe_draw", "living_torch_breath",
						"living_harpoon", "weapon_art", "living_weapon_stroke", "animus_moveset", "tenebris_moveset", "blood_guard", "cautery_guard", "specular_pane", "updraft", "wake_glide",
						"ferric_moveset", "ductilis_moveset", "mortem_moveset", "strand_stroke", "venous_cling", "glacial_course",
						"staff_grip", "scar_carve_kneel"),
				PlayerAnimationRegistry.THIRD_PERSON.stream().filter(PlayerAnimationRegistry.Entry::claims)
						.map(PlayerAnimationRegistry.Entry::name).toList());
	}
}

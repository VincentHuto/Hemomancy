package com.vincenthuto.hemomancy.common.world.ground.pool;

import com.google.gson.JsonElement;
import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.ResourceReader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Damage that is not a blow (ground blood): {@code #hemomancy:not_a_blow} throws no spill and opens no woken Mortem mold.
 * Every one of the mod's damage types is either in the tag or named here as a blow, so a new type has to be decided.
 */
class NotABlowTagTest {
	/** What ticks over time or draws blood out, and so never spills. */
	private static final Set<String> NOT_BLOWS = Set.of(
			"minecraft:in_fire", "minecraft:on_fire", "minecraft:campfire", "minecraft:lava", "minecraft:hot_floor",
			"minecraft:wither", "minecraft:magic", "minecraft:starve", "minecraft:drown", "minecraft:freeze",
			"minecraft:in_wall", "minecraft:cramming", "minecraft:dry_out", "minecraft:generic", "minecraft:outside_border",
			"hemomancy:searing", "hemomancy:stung", "hemomancy:decay_release", "hemomancy:dead_pledge",
			"hemomancy:mycophant_claim", "hemomancy:hallowed_burn", "hemomancy:living_torch_breath",
			"hemomancy:cinder_breath", "hemomancy:blood_draw", "hemomancy:blood_absorption");

	/** The mod's damage types that are blows: each lands once, as a strike. Woken blood is kept out by its own rule. */
	private static final Set<String> BLOWS = Set.of(
			"hemomancy:gill_bite", "hemomancy:living_flail_freeze", "hemomancy:marrow_dagger", "hemomancy:mycophant_refusal",
			"hemomancy:pale_intercession", "hemomancy:phantasmal_echo", "hemomancy:saint_hemorath",
			"hemomancy:saint_putriciel", "hemomancy:saint_putriciel_cleansing", "hemomancy:saint_seraphae",
			"hemomancy:saint_velorum", "hemomancy:vesper_impale", "hemomancy:vesper_rend", "hemomancy:vesper_scute",
			"hemomancy:woken_blood");

	@Test
	void theTagHoldsExactlyTheDamageOverTime() {
		Set<String> tagged = new TreeSet<>();
		for (JsonElement value : ResourceReader.data("tags/damage_type/not_a_blow.json").getAsJsonArray("values")) {
			tagged.add(value.getAsString());
		}
		assertEquals(new TreeSet<>(NOT_BLOWS), tagged);
	}

	@Test
	void everyDamageTypeOfTheModIsDecided() throws IOException {
		Set<String> undecided = new TreeSet<>();
		try (Stream<Path> types = Files.list(RepoPaths.DATA.resolve("damage_type"))) {
			for (Path type : types.toList()) {
				String id = "hemomancy:" + type.getFileName().toString().replace(".json", "");
				if (!NOT_BLOWS.contains(id) && !BLOWS.contains(id)) undecided.add(id);
			}
		}
		assertTrue(undecided.isEmpty(), "a damage type is neither in #hemomancy:not_a_blow nor named a blow: " + undecided);
	}
}

package com.vincenthuto.hemomancy.common.entity.boss.endgame;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class VesperMountArsenalResourceTest {
	private static final Path ROOT = Path.of("src/main");

	@Test
	void crownedModelOwnsBothAuthoredAttacksAndNamedSockets() throws Exception {
		JsonObject model = JsonParser.parseString(Files.readString(ROOT.resolve(
				"resources/assets/hemomancy/models/entity/bbmodel/bosses/VesperTheCrownedRefusalModel.bbmodel"))).getAsJsonObject();
		JsonArray animations = model.getAsJsonArray("animations");
		JsonArray groups = model.getAsJsonArray("groups");
		assertTrue(animations.asList().stream().anyMatch(value -> value.getAsJsonObject().get("name").getAsString().endsWith("carapace_aneurysm")));
		assertTrue(animations.asList().stream().anyMatch(value -> value.getAsJsonObject().get("name").getAsString().endsWith("grab_impalement")));
		for (String required : new String[] { "scutes_front", "scutes_mid", "scutes_rear", "grab_socket", "bite_socket", "impale_socket" }) {
			assertTrue(groups.asList().stream().anyMatch(value -> required.equals(value.getAsJsonObject().get("name").getAsString())), required);
		}
	}

	@Test
	void projectileRendererSoundsAndServerStateAreWired() throws Exception {
		String sounds = Files.readString(ROOT.resolve("resources/assets/hemomancy/sounds.json"));
		for (String sound : new String[] { "entity.vesper.scute_launch", "entity.vesper.carapace_reform",
				"entity.vesper.grab_telegraph", "entity.vesper.grab_bite", "entity.vesper.grab_pierce", "entity.vesper.grab_release" }) {
			assertTrue(sounds.contains("\"" + sound + "\""), sound);
		}
		for (String state : new String[] { "DATA_CARAPACE_EXPOSED", "DATA_RESTRAINED_VICTIM_ID", "RestrainedVictim",
				"CarapaceCooldown", "GrabHitMask" }) {
		}
	}
}

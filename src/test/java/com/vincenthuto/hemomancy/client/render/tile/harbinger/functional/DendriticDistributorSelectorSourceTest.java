package com.vincenthuto.hemomancy.client.render.tile.harbinger.functional;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class DendriticDistributorSelectorSourceTest {
	@Test
	void selectorIsSyncedAndRenderedFromTheBlockEntity() throws IOException {
		String block = read("src/main/resources/assets/hemomancy/models/block/dendritic_distributor.json");

		assertTrue(block.contains("neoforge:obj"), "the nerve tree preserves the Blockbench branch angles");
		assertFalse(block.contains("bouton_lit") || block.contains("selector_"),
				"the static block model must not bake a selection");
	}

	@Test
	void eachPulseLeavesTheGanglionAndReachesTheMatchingBlockbenchBud() throws IOException {
		JsonObject project = JsonParser.parseString(read(
				"src/main/resources/assets/hemomancy/models/block/bbmodel/dendritic_distributor.bbmodel")).getAsJsonObject();
		Map<String, JsonObject> cubes = new HashMap<>();
		project.getAsJsonArray("elements").forEach(value -> {
			JsonObject cube = value.getAsJsonObject();
			cubes.put(cube.get("uuid").getAsString(), cube);
		});
		int count = 0;
		for (var node : project.getAsJsonArray("outliner")) {
			JsonObject group = node.getAsJsonObject();
			String name = group.get("name").getAsString();
			if (!name.startsWith("Socket ")) continue;
			int slot = Integer.parseInt(name.substring("Socket ".length())) - 1;
			JsonObject bud = group.getAsJsonArray("children").asList().stream()
					.map(child -> cubes.get(child.getAsString()))
					.filter(cube -> cube.get("name").getAsString().equals("Mnemonic Ambergris"))
					.findFirst().orElseThrow();
			var lower = bud.getAsJsonArray("from");
			Vec3 origin = new Vec3(lower.get(0).getAsDouble(), lower.get(1).getAsDouble(),
					lower.get(2).getAsDouble()).scale(1 / 16.0);
			var branch = DendriticBranchPaths.forSlot(slot);
			assertEquals(origin, branch.budOrigin(), name);
			assertEquals(new Vec3(8, 8.5, 5.25).scale(1 / 16.0), branch.pulseAt(0));
			assertEquals(origin.x + 1 / 16.0, branch.pulseAt(1).x, 1e-9, name);
			assertEquals(origin.y + 1 / 16.0, branch.pulseAt(1).y, 1e-9, name);
			assertTrue(branch.pulseAt(1).z < origin.z, "pulse lands on the visible face");
			assertTrue(branch.pulseAt(.5F).y > branch.pulseAt(0).y, "pulse moves up the tree");
			count++;
		}
		assertEquals(7, count);
	}
}

package com.vincenthuto.hemomancy.client.model.item;

import com.vincenthuto.hemomancy.support.ResourceReader;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class LivingFlailModelTest {

	@Test
	void heldHandleOrbitLinkAndThrownHeadBakeAsIndependentParts() {
		var root = LivingFlailModel.createBodyLayer().bakeRoot();
		var handle = root.getChild("handle");
		var head = root.getChild("head");
		var chainLink = root.getChild("chain_link");

		assertEquals(13, handle.cubes.size());
		assertEquals(23, head.cubes.size());
		assertEquals(4, chainLink.cubes.size());
		assertEquals(0.0F, head.y);
		assertEquals(0.0F, chainLink.y);
	}

	@Test
	void runtimeAtlasMatchesTheEditableBlockbenchProject() throws Exception {
		var project = ResourceReader.asset("models/item/bbmodel/LivingFlailModel.bbmodel");
		var texture = project.getAsJsonArray("textures").get(0).getAsJsonObject();
		var source = texture.get("source");
		assertNotNull(source, "Blockbench project must embed the baked atlas");
		var embedded = Base64.getDecoder().decode(source.getAsString().split(",", 2)[1]);
		var runtime = ResourceReader.path("assets/hemomancy/textures/entity/model_living_flail.png");
		assertArrayEquals(embedded, Files.readAllBytes(runtime));
	}
}

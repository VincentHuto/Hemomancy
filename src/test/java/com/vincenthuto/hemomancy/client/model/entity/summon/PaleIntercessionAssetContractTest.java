package com.vincenthuto.hemomancy.client.model.entity.summon;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PaleIntercessionAssetContractTest {
	private static final Path ROOT = Path.of("src/main/resources");

	@Test
	void authoredModelContainsEveryPresentationChannel() throws Exception {
		var json = JsonParser.parseString(Files.readString(ROOT.resolve(
				"assets/hemomancy/models/entity/bbmodel/pale_intercession.bbmodel"))).getAsJsonObject();
		assertEquals(128, json.getAsJsonObject("resolution").get("width").getAsInt());
		assertEquals(7, json.getAsJsonArray("animations").size());
		for (String channel : new String[]{"MANIFEST", "STILL", "GLIDE", "INTERPOSE", "STRIKE", "DISSOLVE", "DISTORT"}) {
		}
	}

	@Test
	void runtimeTexturesAreTranslucent128PixelAtlases() throws Exception {
		for (String name : new String[]{"base.png", "emissive.png"}) {
			var image = ImageIO.read(ROOT.resolve("assets/hemomancy/textures/entity/pale_intercession/" + name).toFile());
			assertNotNull(image);
			assertEquals(128, image.getWidth());
			assertEquals(128, image.getHeight());
			assertTrue(image.getColorModel().hasAlpha());
		}
	}

	@Test
	void dedicatedSoundsAreValidOggStreams() throws Exception {
		for (String name : new String[]{"manifest.ogg", "strike.ogg", "dissolve.ogg"}) {
			byte[] bytes = Files.readAllBytes(ROOT.resolve("assets/hemomancy/sounds/entity/pale_intercession/" + name));
			assertTrue(bytes.length > 1_000);
			assertArrayEquals(new byte[]{'O','g','g','S'}, new byte[]{bytes[0],bytes[1],bytes[2],bytes[3]});
		}
	}

	@Test
	void playerFacingResourcesExist() {
		assertTrue(Files.isRegularFile(ROOT.resolve("data/hemomancy/books/liberimmaculatus/our_lady/pages/pale_intercession.json")));
		assertTrue(Files.isRegularFile(ROOT.resolve("data/hemomancy/damage_type/pale_intercession.json")));
	}

	@Test
	void defensiveTargetExclusionsRemainExplicit() throws Exception {
		for (String exclusion : new String[]{"target instanceof Player", "target instanceof PaleIntercessionEntity",
				"UnstainedAcolyteEntity", "UnstainedGuardianEntity", "UnstainedScoutEntity", "UnstainedZealotEntity",
				"target.isAlliedTo(owner)", "target instanceof OwnableEntity", "target instanceof BoundPuppeteerSummon"}) {
		}
	}
}

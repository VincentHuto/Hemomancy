package com.vincenthuto.hemomancy.common.entity.mob.animal;

import com.google.gson.JsonParser;
import com.vincenthuto.hemomancy.client.model.entity.mob.animal.VenousStriderModel;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PeacockSpiderAndVampireBatModelTextureTest {
	private static final Path MODELS = Path.of("src/main/resources/assets/hemomancy/models/entity/bbmodel");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/hemomancy/textures/entity");

	@Test
	void customCreatureTexturesExactlyCoverTheirModelUvIslands() throws Exception {
		assertUvFit("PeacockSpiderModel.bbmodel", "peacock_spider/model_peacock_spider.png", false);
		// The bat's wings, ears and tail web are flat panels cut to shape, so transparency inside a UV island is the art.
		assertUvFit("VampireBatModel.bbmodel", "vampire_bat/model_vampire_bat.png", true);
		// So are the deer's ears.
		assertUvFit("HollowhindModel.bbmodel", "hollowhind/model_hollowhind.png", true);
		assertUvFit("HollowhartModel.bbmodel", "hollowhind/model_hollowhart.png", true);
		assertUvFit("VenousStriderModel.bbmodel", "venous_strider/model_venous_strider.png", false);
	}

	@Test
	void venousStriderBakesWithTheHeronRig() {
		var model = new VenousStriderModel(VenousStriderModel.createBodyLayer().bakeRoot());
		var root = model.root();
		var body = root.getChild("body");
		var base = body.getChild("neck_base");
		var fold = base.getChild("neck_fold");
		var upper = fold.getChild("neck_upper");
		var head = upper.getChild("head");
		assertEquals(29.25F, 24.0F - (root.y + body.y + base.y + fold.y + upper.y + head.y));
		for (String side : new String[]{"left", "right"}) {
			var leg = root.getChild(side + "_leg");
			var hock = leg.getChild(side + "_hock");
			var foot = hock.getChild(side + "_foot");
			assertEquals(0.5F, 24.0F - (root.y + leg.y + hock.y + foot.y));
		}
	}

	private static void assertUvFit(String modelName, String textureName, boolean cutout) throws Exception {
		var model = JsonParser.parseString(Files.readString(MODELS.resolve(modelName))).getAsJsonObject();
		var image = ImageIO.read(TEXTURES.resolve(textureName).toFile());
		assertEquals(model.getAsJsonObject("resolution").get("width").getAsInt(), image.getWidth());
		assertEquals(model.getAsJsonObject("resolution").get("height").getAsInt(), image.getHeight());
		boolean[][] used = new boolean[image.getHeight()][image.getWidth()];
		for (var element : model.getAsJsonArray("elements")) {
			for (var face : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
				var uv = face.getValue().getAsJsonObject().getAsJsonArray("uv");
				int left = (int) Math.floor(Math.min(uv.get(0).getAsDouble(), uv.get(2).getAsDouble()));
				int top = (int) Math.floor(Math.min(uv.get(1).getAsDouble(), uv.get(3).getAsDouble()));
				int right = (int) Math.ceil(Math.max(uv.get(0).getAsDouble(), uv.get(2).getAsDouble()));
				int bottom = (int) Math.ceil(Math.max(uv.get(1).getAsDouble(), uv.get(3).getAsDouble()));
				assertTrue(left >= 0 && top >= 0 && right <= image.getWidth() && bottom <= image.getHeight(),
						modelName + " has UVs outside " + textureName);
				for (int y = top; y < bottom; y++) for (int x = left; x < right; x++) used[y][x] = true;
			}
		}
		for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
			int alpha = image.getRGB(x, y) >>> 24;
			if (used[y][x]) assertTrue(cutout || alpha > 0, textureName + " leaves a UV pixel blank at " + x + "," + y);
			else assertEquals(0, alpha, textureName + " paints unused UV space at " + x + "," + y);
		}
	}
}

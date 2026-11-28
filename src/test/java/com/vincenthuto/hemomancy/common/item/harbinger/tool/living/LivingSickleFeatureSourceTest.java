package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class LivingSickleFeatureSourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();

	@Test
	void oldPruningRiteIsRetiredAndSickleModelExists() throws IOException {
		assertFalse(Files.exists(ROOT.resolve(
				"src/main/resources/data/hemomancy/recipe/cardinal_rite/pruning_of_qliphoth.json")));
		Path model = ROOT.resolve("src/main/resources/assets/hemomancy/models/item/living_sickle.json");
		assertTrue(Files.exists(model));
		String json = Files.readString(model);
		assertTrue(json.contains("\"parent\": \"builtin/entity\""));
	}

	@Test
	void sickleUsesTheCurvedBlockbenchModelAndSharedTexture() throws IOException {
		Path bbmodel = ROOT.resolve("src/main/resources/assets/hemomancy/models/item/bbmodel/LivingSickleModel.bbmodel");
		Path texture = ROOT.resolve("src/main/resources/assets/hemomancy/textures/entity/model_living_sickle.png");

		String blockbenchModel = Files.readString(bbmodel);
		assertTrue(blockbenchModel.contains("model_living_sickle.png"));
		assertTrue(blockbenchModel.contains("data:image/png;base64,"), "the Blockbench project must carry its texture");
		assertTrue(Files.size(texture) > 0L, "the living sickle texture must be present");
	}

}

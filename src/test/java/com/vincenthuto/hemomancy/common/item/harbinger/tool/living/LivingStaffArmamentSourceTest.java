package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class LivingStaffArmamentSourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();

	@Test
	void livingStaffArmamentIsWired() throws IOException {
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");

		assertContains("torch lang", lang, "\"item.hemomancy.living_torch\": \"Living Torch\"");
		assertContains("flail lang", lang, "\"item.hemomancy.living_flail\": \"Living Flail\"");

		assertResource("torch item model", "src/main/resources/assets/hemomancy/models/item/living_torch.json");
		assertResource("flail item model", "src/main/resources/assets/hemomancy/models/item/living_flail.json");
		assertResource("torch renderer texture", "src/main/resources/assets/hemomancy/textures/entity/model_living_torch.png");
		assertResource("flail renderer texture", "src/main/resources/assets/hemomancy/textures/entity/model_living_flail.png");
		assertResource("torch memory overlay", "src/main/resources/assets/hemomancy/textures/item/memories/memory_living_torch_overlay.png");
		assertResource("flail memory overlay", "src/main/resources/assets/hemomancy/textures/item/memories/memory_living_flail_overlay.png");

		String torchModel = read("src/main/resources/assets/hemomancy/models/item/living_torch.json");
		String flailModel = read("src/main/resources/assets/hemomancy/models/item/living_flail.json");
		assertContains("torch item model uses custom renderer", torchModel, "\"parent\": \"builtin/entity\"");
		assertContains("flail item model uses custom renderer", flailModel, "\"parent\": \"builtin/entity\"");

	}

	private static void assertResource(String label, String path) {
		if (!Files.exists(ROOT.resolve(path))) {
			throw new AssertionError(label + " missing at " + path);
		}
	}
}

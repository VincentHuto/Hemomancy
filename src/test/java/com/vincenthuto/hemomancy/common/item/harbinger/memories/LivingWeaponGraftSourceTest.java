package com.vincenthuto.hemomancy.common.item.harbinger.memories;

import org.junit.jupiter.api.Test;
import com.vincenthuto.hemomancy.support.EnglishText;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;

public final class LivingWeaponGraftSourceTest {
	private static final Path ROOT = Path.of("").toAbsolutePath();

	private LivingWeaponGraftSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String graftModel = read("src/main/resources/assets/hemomancy/models/item/living_weapon_graft.json");

		for (String name : new String[] { "BLADE", "AXE", "SPEAR", "CLAWS", "CROSSBOW", "TORCH", "FLAIL" }) {
		}

		if (!"Blade Graft".equals(EnglishText.of("living_weapon_form.hemomancy.blade.graft"))) {
			throw new AssertionError("blade graft keeps its English name");
		}

		assertContains("graft base model uses form predicate", graftModel, "\"hemomancy:form\"");
		for (String name : new String[] { "blade", "axe", "spear", "claws", "crossbow", "torch", "flail" }) {
			String model = read("src/main/resources/assets/hemomancy/models/item/living_weapon_graft_" + name + ".json");
			assertContains("graft " + name + " model keeps graft base texture", model,
					"\"layer0\": \"hemomancy:item/hematic_memory\"");
			assertContains("graft " + name + " model uses old memory overlay", model,
					"\"layer1\": \"hemomancy:item/memories/memory_living_" + name + "_overlay\"");
		}
		assertNoPath("src/main/resources/assets/hemomancy/models/item/living_weapon_graft_vesper.json");
	}

	private static String read(String path) throws IOException {
		Path absolute = ROOT.resolve(path);
		if (!Files.exists(absolute)) {
			throw new AssertionError("missing " + path);
		}
		return Files.readString(absolute).replace("\r\n", "\n");
	}

	private static void assertNoPath(String path) {
		if (Files.exists(ROOT.resolve(path))) {
			throw new AssertionError("unexpected path exists: " + path);
		}
	}
}

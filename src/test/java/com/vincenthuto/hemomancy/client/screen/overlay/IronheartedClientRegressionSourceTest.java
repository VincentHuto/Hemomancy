package com.vincenthuto.hemomancy.client.screen.overlay;

import com.vincenthuto.hemomancy.common.manipulation.ferric.IronheartedRules;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class IronheartedClientRegressionSourceTest {
	@Test
	void regeneratingIronHeartFollowsVanillaHeartBounce() {
		assertEquals(98, IronheartedRules.ironHeartY(100, 3, true, 28, 20.0F));
		assertEquals(100, IronheartedRules.ironHeartY(100, 2, true, 28, 20.0F));
		assertEquals(100, IronheartedRules.ironHeartY(100, 3, false, 28, 20.0F));
	}

	@Test
	void ironHeartUsesOneBriefPulsePerSecond() {
		assertTrue(IronheartedRules.ironHeartPulse(0));
		assertTrue(IronheartedRules.ironHeartPulse(3));
		assertFalse(IronheartedRules.ironHeartPulse(4));
		assertFalse(IronheartedRules.ironHeartPulse(19));
		assertTrue(IronheartedRules.ironHeartPulse(20));
	}

	@Test
	void formingIronHeartFadesInBeforeItFills() {
		var fading = IronheartedRules.ironHeartFormation(0.0F, 0.25F);
		assertEquals(0.5F, fading.emptyAlpha());
		assertEquals(0.0F, fading.fill());

		var filling = IronheartedRules.ironHeartFormation(0.0F, 0.75F);
		assertEquals(1.0F, filling.emptyAlpha());
		assertEquals(0.5F, filling.fill());

		var existing = IronheartedRules.ironHeartFormation(0.5F, 0.5F);
		assertEquals(1.0F, existing.emptyAlpha());
		assertEquals(0.5F, existing.fill());
	}

	@Test
	void removedIronHeartsPlayThreeCrackFrames() {
		assertEquals(2, IronheartedRules.removedIronHeartSlots(6.0F, 2.0F));
		assertEquals(0, IronheartedRules.removedIronHeartSlots(6.0F, 5.0F));
		assertEquals(0, IronheartedRules.removedIronHeartSlots(2.0F, 4.0F));

		assertEquals(0, IronheartedRules.ironHeartCrackFrame(100L, 100L));
		assertEquals(1, IronheartedRules.ironHeartCrackFrame(100L, 104L));
		assertEquals(2, IronheartedRules.ironHeartCrackFrame(100L, 108L));
		assertEquals(-1, IronheartedRules.ironHeartCrackFrame(100L, 112L));
	}

	@Test
	void ironHeartArtworkIsTextureBacked() throws IOException {
		List<String> vanillaHeartMask = List.of(
				"..##.##..",
				".#######.",
				"#########",
				"#########",
				"#########",
				".#######.",
				"..#####..",
				"...###...",
				"....#....");

		for (String name : new String[] {"empty", "full", "pulse"}) {
			String directory = name.equals("empty") ? "textures/gui/sprites/manipulation/ironhearted/" : "textures/gui/manipulation/ironhearted/";
			var image = ImageIO.read(Path.of("src/main/resources/assets/hemomancy/" + directory
					+ "iron_heart_" + name + ".png").toFile());
			assertNotNull(image);
			assertEquals(9, image.getWidth());
			assertEquals(9, image.getHeight());
			assertEquals(vanillaHeartMask, alphaMask(image));
		}
	}

	@Test
	void removedIronHeartUsesEditableCrackFrames() throws IOException {

		var full = ImageIO.read(Path.of(
				"src/main/resources/assets/hemomancy/textures/gui/manipulation/ironhearted/iron_heart_full.png").toFile());
		for (int frame = 0; frame < 3; frame++) {
			var cracked = ImageIO.read(Path.of("src/main/resources/assets/hemomancy/textures/gui/manipulation/ironhearted/"
					+ "iron_heart_crack_" + frame + ".png").toFile());
			assertNotNull(cracked);
			assertEquals(9, cracked.getWidth());
			assertEquals(9, cracked.getHeight());
			assertFalse(java.util.Arrays.equals(full.getRGB(0, 0, 9, 9, null, 0, 9),
					cracked.getRGB(0, 0, 9, 9, null, 0, 9)));
		}
	}

	@Test
	void ironheartedUsesItsDedicatedFerricHeartArtwork() throws IOException {

		assertTrue(read("src/main/resources/assets/hemomancy/models/item/memory_ironhearted.json")
				.contains("hemomancy:item/memories/memory_ironhearted_overlay"));
	}

	private static List<String> alphaMask(java.awt.image.BufferedImage image) {
		List<String> rows = new ArrayList<>();
		for (int y = 0; y < image.getHeight(); y++) {
			StringBuilder row = new StringBuilder();
			for (int x = 0; x < image.getWidth(); x++) {
				row.append((image.getRGB(x, y) >>> 24) == 0 ? '.' : '#');
			}
			rows.add(row.toString());
		}
		return rows;
	}
}

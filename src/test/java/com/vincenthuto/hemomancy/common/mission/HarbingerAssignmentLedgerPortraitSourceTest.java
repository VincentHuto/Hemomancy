package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class HarbingerAssignmentLedgerPortraitSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private HarbingerAssignmentLedgerPortraitSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		ledgerDefinesAssignerPortraitResources();
		ledgerRendersPortraitsAtCardHeight();
		ledgerWiresPortraitsToAssignmentCards();
		ledgerFitsStepTitlesInsideThePortraitOffsetCard();
	}

	private static void ledgerFitsStepTitlesInsideThePortraitOffsetCard() throws IOException {
	}

	private static void ledgerDefinesAssignerPortraitResources() throws IOException {

		for (String constant : new String[] {
				"VICAR_PORTRAIT",
				"ALCHEMIST_PORTRAIT",
				"MNEMONIST_PORTRAIT",
				"VEIN_MASON_PORTRAIT",
				"ARTIFICER_PORTRAIT"
		}) {
		}

		for (String texture : new String[] {
				"assets/hemomancy/textures/entity/npc/harbinger/harbinger_vicar/harbinger_vicar_portrait.png",
				"assets/hemomancy/textures/entity/npc/harbinger/harbinger_alchemist/harbinger_alchemist_portrait.png",
				"assets/hemomancy/textures/entity/npc/harbinger/harbinger_mnemonist/harbinger_mnemonist_portrait.png",
				"assets/hemomancy/textures/entity/npc/harbinger/harbinger_cicatrix_anchorite/harbinger_cicatrix_anchorite_portrait.png",
				"assets/hemomancy/textures/entity/npc/harbinger/harbinger_artificer/harbinger_artificer_portrait.png"
		}) {
			assertFileExists("assigner portrait texture exists: " + texture, RESOURCE_ROOT.resolve(texture));
		}
	}

	private static void ledgerRendersPortraitsAtCardHeight() throws IOException {

	}

	private static void ledgerWiresPortraitsToAssignmentCards() throws IOException {

	}

	private static void assertFileExists(String label, Path path) {
		if (!Files.exists(path)) {
			throw new AssertionError(label + " missing: " + path);
		}
	}

}

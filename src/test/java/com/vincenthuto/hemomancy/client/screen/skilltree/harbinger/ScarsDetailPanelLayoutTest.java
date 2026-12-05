package com.vincenthuto.hemomancy.client.screen.skilltree.harbinger;

import com.vincenthuto.hemomancy.client.screen.skilltree.shared.RecipeMapInspectorLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class ScarsDetailPanelLayoutTest {
	@Test
	void scarDetailsMatchExpandedCraftingAndRitesInspectorWidth() {
		for (int width : new int[] { 1200, 800, 640 }) {
			assertEquals(RecipeMapInspectorLayout.expandedPanelWidth(width), ScarsTabView.detailPanelWidth(width),
					"the scar details share the Rites & Crafts inspector's width at " + width);
		}
		// The inspector's widths since ccf617b2e: a quarter-and-a-bit of a wide screen held to 210..280, an overlay
		// on a narrow one held to 160..240.
		assertEquals(280, ScarsTabView.detailPanelWidth(1200));
		assertEquals(210, ScarsTabView.detailPanelWidth(800));
		assertEquals(240, ScarsTabView.detailPanelWidth(640));
	}
}

package com.vincenthuto.hemomancy.client.screen.overlay;

import com.vincenthuto.hemomancy.client.screen.overlay.MovesetHudLayout.Box;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerbPreviewLayoutTest {
	/** The review window, a small one and a large one, in screen pixels. */
	private static final int[][] WINDOWS = {{1280, 720}, {854, 480}, {1920, 1080}};
	private static final int[] GUI_SCALES = {2, 3, 4};

	@Test
	void neitherMarkCoversTheCrosshairAtGuiScalesTwoToFour() {
		for (int[] window : WINDOWS) for (int scale : GUI_SCALES) {
			int width = (int) Math.ceil(window[0] / (double) scale), height = (int) Math.ceil(window[1] / (double) scale);
			VerbPreviewLayout layout = VerbPreviewLayout.place(width, height, scale);
			String where = window[0] + "x" + window[1] + " gui " + scale;
			Box crosshair = layout.crosshair();
			assertEquals(new Box((width - 15) / 2 * scale, (height - 15) / 2 * scale, 15 * scale, 15 * scale), crosshair,
					"the crosshair's box is not vanilla's: " + where);
			assertFalse(layout.projection().overlaps(crosshair), "the Projection mark covers the crosshair: " + where);
			assertFalse(layout.absorption().overlaps(crosshair), "the Absorption mark covers the crosshair: " + where);
			assertFalse(layout.projection().overlaps(layout.absorption()), "the marks overlap: " + where);
			assertTrue(layout.projection().x() >= crosshair.right(), "Projection is not on the right: " + where);
			assertTrue(layout.absorption().right() <= crosshair.x(), "Absorption is not on the left: " + where);
			Box screen = new Box(0, 0, width * scale, height * scale);
			assertTrue(screen.contains(layout.projection()) && screen.contains(layout.absorption()), "a mark leaves the screen: " + where);
			for (Box mark : new Box[]{layout.projection(), layout.absorption()}) {
				assertTrue(mark.w() < crosshair.w() && mark.h() < crosshair.h(), "a mark is as large as the crosshair: " + where);
				assertTrue(mark.contains(layout.icon(mark)), "the icon leaves its rim: " + where);
				assertEquals(VerbPreviewLayout.ICON * layout.pixel(), layout.icon(mark).w(),
						"the icon is not a whole number of screen pixels per icon pixel: " + where);
				int middle = mark.y() * 2 + mark.h(), cross = crosshair.y() * 2 + crosshair.h();
				assertTrue(Math.abs(middle - cross) <= 2, "a mark is not level with the crosshair: " + where);
			}
		}
	}
}

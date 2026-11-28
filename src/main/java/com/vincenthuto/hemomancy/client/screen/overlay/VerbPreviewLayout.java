package com.vincenthuto.hemomancy.client.screen.overlay;

import com.vincenthuto.hemomancy.client.screen.overlay.MovesetHudLayout.Box;

/**
 * Where the idle verb preview's two marks sit (blood moveset, stage 2), in whole screen pixels: one each side of the
 * crosshair, Absorption on the left and Projection on the right, as the two buttons are, level with the crosshair's
 * middle and a little clear of its box. Each mark is a 16-pixel icon in a one-pixel rim, drawn at a whole number of
 * screen pixels per icon pixel (one at GUI scales 2 and 3, two at 4), so it stays smaller than the crosshair. Pure: no
 * client class, so it is tested on the JVM.
 */
public record VerbPreviewLayout(int pixel, Box crosshair, Box projection, Box absorption) {
	/** Vanilla's crosshair: a 15 by 15 GUI-pixel sprite, its corner at half the screen less 15, halved. */
	public static final int CROSSHAIR = 15;
	public static final int ICON = 16;
	public static final int RIM = 1;
	/** GUI pixels between the crosshair's box and a mark. */
	public static final int GAP = 2;

	/** The marks for a {@code guiWidth} by {@code guiHeight} GUI screen drawn at {@code guiScale}. */
	public static VerbPreviewLayout place(int guiWidth, int guiHeight, int guiScale) {
		int gui = Math.max(1, guiScale);
		int pixel = Math.max(1, gui / 2);
		int size = (ICON + RIM * 2) * pixel;
		Box crosshair = new Box((guiWidth - CROSSHAIR) / 2 * gui, (guiHeight - CROSSHAIR) / 2 * gui, CROSSHAIR * gui,
				CROSSHAIR * gui);
		int gap = GAP * gui;
		int y = crosshair.y() + (crosshair.h() - size) / 2;
		Box projection = new Box(crosshair.right() + gap, y, size, size);
		Box absorption = new Box(crosshair.x() - gap - size, y, size, size);
		return new VerbPreviewLayout(pixel, crosshair, projection, absorption);
	}

	/** The icon's square inside {@code mark}, inside its rim. */
	public Box icon(Box mark) {
		return new Box(mark.x() + RIM * pixel, mark.y() + RIM * pixel, ICON * pixel, ICON * pixel);
	}
}

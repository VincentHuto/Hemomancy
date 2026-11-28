package com.vincenthuto.hemomancy.compat.jei;

import com.vincenthuto.hemomancy.client.screen.item.ScryingDiagnosticsScreen;
import com.vincenthuto.hemomancy.client.screen.tile.functional.MnemonicReliquaryScreen;
import com.vincenthuto.hemomancy.client.screen.tile.functional.StaffCradleScreen;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * JEI's room beside Hemomancy's wide station screens (the Staff Cradle, the Mnemonic Reliquary, the Scrying
 * Diagnostics). JEI puts its bookmark and history buttons in the bottom-left corner of the strip left of a screen's
 * panel, and it places them there whatever exclusion areas a screen declares; on a window where the panel reaches the
 * edge (the Cradle at 1280 by 720, GUI scale 3) they drew over the panel. Each of these screens declares its own
 * properties: the panel as it is drawn while the strip beside it holds JEI's buttons, and none (no JEI overlay on that
 * screen) while it does not.
 */
public final class WideScreenJeiRoom {
	/** JEI's inset round its strip (6), the bookmark button (20), the gap (2), the history button (20) and the inset. */
	public static final int BUTTONS_STRIP = 6 + 20 + 2 + 20 + 6;

	private WideScreenJeiRoom() {
	}

	/** Whether a panel starting {@code guiLeft} pixels from the screen's left edge leaves JEI's buttons their strip. */
	public static boolean leavesRoom(int guiLeft) {
		return guiLeft >= BUTTONS_STRIP;
	}

	static void register(IGuiHandlerRegistration registration) {
		registration.addGuiScreenHandler(StaffCradleScreen.class, WideScreenJeiRoom::properties);
		registration.addGuiScreenHandler(MnemonicReliquaryScreen.class, WideScreenJeiRoom::properties);
		registration.addGuiScreenHandler(ScryingDiagnosticsScreen.class, WideScreenJeiRoom::properties);
	}

	private static <T extends AbstractContainerScreen<?>> IGuiProperties properties(T screen) {
		if (!leavesRoom(screen.getGuiLeft())) return null;
		return new Properties(screen.getClass(), screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(),
				screen.getYSize(), screen.width, screen.height);
	}

	private record Properties(Class<? extends Screen> screenClass, int guiLeft, int guiTop, int guiXSize, int guiYSize,
			int screenWidth, int screenHeight) implements IGuiProperties {
	}
}

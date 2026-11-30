package com.vincenthuto.hemomancy.client.data;

import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import net.minecraft.resources.ResourceLocation;

public final class ChamberOfWillClientData {
	private static ResourceLocation skyTheme = ChamberOfWillManager.THEME_WILL_DEFAULT;
	private static int tier = 0;
	private static int radius = ChamberOfWillManager.BASE_ROOM_RADIUS;
	private static int qliphothPomesConsumed = 0;
	private static boolean skyCracked = false;
	/** Whether a sync has arrived since the last clear, so the first one after a login is not read as a fresh crack. */
	private static boolean synced = false;
	/** Set when a sync turns the crack on after an uncracked one; taken once by the sky's tear. */
	private static boolean tearPending = false;

	private ChamberOfWillClientData() {
	}

	/** A sync that leaves the cracked sky as it was. */
	public static void set(ResourceLocation theme, int chamberTier, int chamberRadius, int pomeCount) {
		set(theme, chamberTier, chamberRadius, pomeCount, skyCracked);
	}

	public static void set(ResourceLocation theme, int chamberTier, int chamberRadius, int pomeCount, boolean cracked) {
		skyTheme = theme != null ? theme : ChamberOfWillManager.THEME_WILL_DEFAULT;
		tier = Math.max(0, chamberTier);
		radius = Math.max(ChamberOfWillManager.BASE_ROOM_RADIUS, chamberRadius);
		qliphothPomesConsumed = Math.max(0, Math.min(9, pomeCount));
		if (cracked && !skyCracked && synced) tearPending = true;
		if (!cracked) tearPending = false;
		skyCracked = cracked;
		synced = true;
	}

	public static ResourceLocation skyTheme() {
		return skyTheme;
	}

	public static int tier() {
		return tier;
	}

	public static int radius() {
		return radius;
	}

	public static int qliphothPomesConsumed() {
		return qliphothPomesConsumed;
	}

	/** Whether the owner's Chamber sky is cracked. */
	public static boolean skyCracked() {
		return skyCracked;
	}

	/**
	 * True once after the sky has just cracked while the player watched (an uncracked sync, then a cracked one); the
	 * sky's tear takes it to play its one-time tearing look. A login into an already cracked sky never sets it.
	 */
	public static boolean takeTear() {
		boolean pending = tearPending;
		tearPending = false;
		return pending;
	}

	public static void clear() {
		skyTheme = ChamberOfWillManager.THEME_WILL_DEFAULT;
		tier = 0;
		radius = ChamberOfWillManager.BASE_ROOM_RADIUS;
		qliphothPomesConsumed = 0;
		skyCracked = false;
		synced = false;
		tearPending = false;
	}
}

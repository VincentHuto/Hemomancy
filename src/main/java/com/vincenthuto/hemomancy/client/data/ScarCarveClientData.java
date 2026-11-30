package com.vincenthuto.hemomancy.client.data;

import java.util.Arrays;

import javax.annotation.Nullable;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The owner's open scar carve as their server last sent it ({@code ScarCarveStatePacket}): which scar, the layer
 * being cut, the layers already kept, the current layer's opened cells, the strays still showing, and the look the
 * carve opened on. The view reads only this, so it is the owner's alone; nobody else's carve is ever sent. It also
 * remembers, on its own tick count, when each cell was cut or strayed and when the last layer closed, for the view's
 * flashes. Cleared by the closing packet, on player clone, on logout and on level unload.
 */
public final class ScarCarveClientData {
	private static final int CELLS = 64;
	private static final long NEVER = Long.MIN_VALUE / 4;

	private static boolean active;
	@Nullable
	private static ResourceLocation scarId;
	@Nullable
	private static KeptScar closed;
	@Nullable
	private static OfferingUse offering;
	private static int layer;
	private static int carvedLayers;
	private static long opened;
	private static long strays;
	private static float yaw0;
	private static float pitch0;
	/** Client ticks counted by the view while a carve is open; the flashes are timed on it. */
	private static long ticks;
	private static final long[] CUT_AT = new long[CELLS];
	private static final long[] STRAY_AT = new long[CELLS];
	private static long layerClosedAt = NEVER;

	static {
		Arrays.fill(CUT_AT, NEVER);
		Arrays.fill(STRAY_AT, NEVER);
	}

	private ScarCarveClientData() {
	}

	/** One state from the server. A closing state ({@code open} false) clears the carve. */
	public static void set(boolean open, @Nullable ResourceLocation scar, int currentLayer, int keptLayers,
			long openedCells, long strayCells, float openingYaw, float openingPitch) {
		set(open, scar, currentLayer, keptLayers, openedCells, strayCells, openingYaw, openingPitch, null);
	}

	public static void set(boolean open, @Nullable ResourceLocation scar, int currentLayer, int keptLayers,
			long openedCells, long strayCells, float openingYaw, float openingPitch, @Nullable ItemStack consumed) {
		boolean sameCarve = active && scar != null && scar.equals(scarId);
		OfferingUse payment = sameCarve && keptLayers > carvedLayers && consumed != null && !consumed.isEmpty()
				? new OfferingUse(scar, keptLayers, consumed, !open) : null;
		if (!open || scar == null) {
			KeptScar last = sameCarve && keptLayers > 0 ? new KeptScar(scar, keptLayers) : null;
			clear();
			closed = last;
			offering = payment;
			return;
		}
		closed = null;
		if (payment != null || !sameCarve) offering = payment;
		if (!sameCarve) {
			Arrays.fill(CUT_AT, NEVER);
			Arrays.fill(STRAY_AT, NEVER);
			layerClosedAt = NEVER;
		}
		if (sameCarve && keptLayers > carvedLayers) layerClosedAt = ticks;
		long previouslyOpened = sameCarve && currentLayer == layer ? opened : 0L;
		long previousStrays = sameCarve ? strays : 0L;
		stamp(CUT_AT, openedCells & ~previouslyOpened);
		stamp(STRAY_AT, strayCells & ~previousStrays);
		active = true;
		scarId = scar;
		layer = currentLayer;
		carvedLayers = keptLayers;
		opened = openedCells;
		strays = strayCells;
		yaw0 = openingYaw;
		pitch0 = openingPitch;
	}

	private static void stamp(long[] times, long cells) {
		for (int cell = 0; cell < CELLS; cell++) {
			if ((cells & (1L << cell)) != 0L) times[cell] = ticks;
		}
	}

	/** One client tick of an open carve. */
	public static void tick() {
		if (active) ticks++;
	}

	public static boolean isActive() {
		return active;
	}

	@Nullable
	public static ResourceLocation scarId() {
		return scarId;
	}

	/** The close packet's kept work, for the camera's return flight. */
	@Nullable
	public static KeptScar closed() {
		return closed;
	}

	@Nullable
	public static OfferingUse pollOffering() {
		OfferingUse payment = offering;
		offering = null;
		return payment;
	}

	public record OfferingUse(ResourceLocation scarId, int layer, ItemStack stack, boolean finished) {}

	public record KeptScar(ResourceLocation scarId, int layers) {}

	/** The layer being cut, 1-based; above the scar's layer count once every layer is kept. */
	public static int layer() {
		return layer;
	}

	public static int carvedLayers() {
		return carvedLayers;
	}

	public static long opened() {
		return opened;
	}

	public static long strays() {
		return strays;
	}

	public static float yaw0() {
		return yaw0;
	}

	public static float pitch0() {
		return pitch0;
	}

	/** Ticks since this cell was cut, or a very large number when it never was in this carve. */
	public static long cutAge(int cell) {
		return ticks - CUT_AT[cell];
	}

	/** Ticks since this cell last strayed, or a very large number. */
	public static long strayAge(int cell) {
		return ticks - STRAY_AT[cell];
	}

	/** Ticks since a layer last closed in this carve, or a very large number. */
	public static long layerClosedAge() {
		return ticks - layerClosedAt;
	}

	/** Respawn and dimension change clone the local player: the carve is over on the server too. */
	public static void playerCloned() {
		clear();
	}

	public static void levelUnloaded() {
		clear();
	}

	public static void clear() {
		active = false;
		offering = null;
		scarId = null;
		closed = null;
		layer = 0;
		carvedLayers = 0;
		opened = 0L;
		strays = 0L;
		yaw0 = 0.0F;
		pitch0 = 0.0F;
		ticks = 0L;
		Arrays.fill(CUT_AT, NEVER);
		Arrays.fill(STRAY_AT, NEVER);
		layerClosedAt = NEVER;
	}
}

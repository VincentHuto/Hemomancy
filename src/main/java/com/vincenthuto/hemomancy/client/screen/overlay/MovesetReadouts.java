package com.vincenthuto.hemomancy.client.screen.overlay;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Readouts a school move keeps on its moveset cell (blood moveset, stage 3), keyed by the owner memory's id so the
 * moveset panel names no school: two fills over the cell, a pale one rising from the bottom and a dark one hanging from
 * the top, and a line the panel shows under its binding while there is something to read. A school's client class
 * registers its readout at client setup (Mortem's Dead Pledge: pledged rising, owed hanging).
 */
public final class MovesetReadouts {
	/** One move's readout, read on the owner's client. */
	public interface Readout {
		/** The pale fill rising from the cell's bottom, 0 to 1. */
		float rising(Player player);

		/** The dark fill hanging from the cell's top, 0 to 1. */
		float draining(Player player);

		/** What the panel names while there is something to read, or null. */
		@Nullable
		Component line(Player player);
	}

	/** The pale fill and the dark fill, each partly clear so the memory's icon still shows through. */
	private static final int RISING = 0x8CD8CDB0, DRAINING = 0xB43A0A12, DRAINING_EDGE = 0xE07A1020;

	private static final Map<String, Readout> READOUTS = new ConcurrentHashMap<>();

	private MovesetReadouts() {
	}

	/** {@code ownerId}'s cell shows {@code readout}. */
	public static void register(String ownerId, Readout readout) {
		if (ownerId != null && readout != null) READOUTS.put(ownerId, readout);
	}

	/** Draws {@code ownerId}'s fills, if it has a readout, over its cell at {@code x}, {@code y}. */
	public static void fill(GuiGraphics gfx, Player player, String ownerId, int x, int y, int w, int h) {
		Readout readout = ownerId == null ? null : READOUTS.get(ownerId);
		if (readout == null || player == null) return;
		int inner = Math.max(0, h - 2);
		int rising = Math.round(inner * clamp(readout.rising(player)));
		int draining = Math.round(inner * clamp(readout.draining(player)));
		if (rising > 0) gfx.fill(x + 1, y + 1 + inner - rising, x + w - 1, y + 1 + inner, RISING);
		if (draining > 0) {
			gfx.fill(x + 1, y + 1, x + w - 1, y + 1 + draining, DRAINING);
			gfx.fill(x + 1, y + draining, x + w - 1, y + 1 + draining, DRAINING_EDGE);
		}
	}

	/** The first registered readout with something to read, for the panel's name line. */
	public static Optional<Component> line(Player player) {
		if (player == null) return Optional.empty();
		for (Readout readout : READOUTS.values()) {
			Component line = readout.line(player);
			if (line != null) return Optional.of(line);
		}
		return Optional.empty();
	}

	private static float clamp(float value) {
		return Float.isFinite(value) ? Math.max(0.0F, Math.min(1.0F, value)) : 0.0F;
	}
}

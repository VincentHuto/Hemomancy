package com.vincenthuto.hemomancy.client.data;

import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.lux.SpecularPaneRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Every Specular Pane this client sees (Lux's school guard, blood moveset stage 3), read from the caster's keyed
 * {@code SPECULAR_PANE} cue: when it was raised and whether fresh, the last blow it glared and where, and when it came
 * down. A refreshed cue keeps its first age, so the raise, the struck flare and the lower each need their own clock;
 * the cue reaches every client near the caster, so the pane's look and pose read the same for a player and an onlooker.
 */
public final class SpecularPaneClientState {
	/** How long a lowered pane is remembered for its fray. */
	private static final long FORGET_AFTER = 20L;

	/** One caster's pane as the cues told it. */
	public static final class Pane {
		private final long raisedAt;
		private boolean fresh;
		private long struckAt = -1;
		private Vec3 contact;
		private long loweredAt = -1;

		private Pane(long raisedAt) {
			this.raisedAt = raisedAt;
		}

		/** The game tick the pane's first cue arrived. */
		public long raisedAt() {
			return raisedAt;
		}

		/** Whether it went up fresh (a return off it leaves quicker and lights longer). */
		public boolean fresh() {
			return fresh;
		}

		/** The game tick of the last glared blow, or -1. */
		public long struckAt() {
			return struckAt;
		}

		/** Where the last glared blow met the pane, in the world, or null. */
		public Vec3 contact() {
			return contact;
		}

		/** The game tick the pane came down, or -1 while it stands. */
		public long loweredAt() {
			return loweredAt;
		}
	}

	private static final Map<Integer, Pane> PANES = new HashMap<>();
	private static ClientLevel world;

	private SpecularPaneClientState() {
	}

	/** Reads one cue; anything but a pane keyed to a caster is ignored. */
	public static void accept(ManipulationVisualPacket packet, ClientLevel level) {
		if (packet.form() != ManipulationVisuals.Form.SPECULAR_PANE || packet.entityId() < 0 || level == null) return;
		if (world != level) {
			PANES.clear();
			world = level;
		}
		long now = level.getGameTime();
		PANES.values().removeIf(pane -> pane.loweredAt >= 0 && now - pane.loweredAt > FORGET_AFTER);
		Pane pane = PANES.get(packet.entityId());
		if (packet.ticks() <= 0) {
			if (pane != null && pane.loweredAt < 0) pane.loweredAt = now;
			return;
		}
		if (pane == null || pane.loweredAt >= 0) {
			pane = new Pane(now);
			PANES.put(packet.entityId(), pane);
		}
		if (packet.count() == SpecularPaneRules.CUE_FRESH) pane.fresh = true;
		if (packet.count() == SpecularPaneRules.CUE_STRUCK) {
			pane.struckAt = now;
			pane.contact = packet.to();
		}
	}

	/** {@code entityId}'s pane, standing or fraying, or null. */
	public static Pane of(int entityId) {
		return PANES.get(entityId);
	}

	/** Whether {@code entityId} holds a pane up now. */
	public static boolean raised(int entityId) {
		Pane pane = PANES.get(entityId);
		return pane != null && pane.loweredAt < 0;
	}

	public static void clear() {
		PANES.clear();
		world = null;
	}
}

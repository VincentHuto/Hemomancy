package com.vincenthuto.hemomancy.common.encounter.carve;

import com.vincenthuto.hemomancy.common.network.scar.ScarCarveStatePacket;
import com.vincenthuto.hemomancy.common.recipe.ScarLayers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * One open carve: the scar, the layer being cut, its open cells and the strays still showing, where the blade last
 * was, and the look the blade's window is centred on. Server session state, held by {@link ScarCarving}; what outlives
 * it is only the layers kept on the player.
 */
final class ScarCarveSession {
	final ResourceLocation scarId;
	final float yaw0;
	final float pitch0;
	/** Whether a Chamber visit was running when the cut opened; its end then ends the carve. */
	final boolean visitAtBegin;
	int layer;
	long opened;
	long strays;
	private final int[] strayTicks = new int[ScarLayers.SIZE * ScarLayers.SIZE];
	/** The cell under the blade on the last cut tick, or -1 while it is lifted. */
	int lastCell = -1;
	/** False until the use that opened the cut is released, so the opening hold does not cut. */
	boolean armed;
	/** What the closed layer is waiting on, so its message is sent once per reason. */
	ScarCarving.Refusal waiting;
	long nextRetry;

	ScarCarveSession(ResourceLocation scarId, int layer, float yaw0, float pitch0, boolean visitAtBegin) {
		this.scarId = scarId;
		this.layer = layer;
		this.yaw0 = yaw0;
		this.pitch0 = pitch0;
		this.visitAtBegin = visitAtBegin;
	}

	/** Shows a stray cut for {@link ScarCarvingRules#STRAY_CLOSE_TICKS}; false when it is already showing. */
	boolean openStray(int cell) {
		long bit = 1L << cell;
		if ((strays & bit) != 0L) return false;
		strays |= bit;
		strayTicks[cell] = ScarCarvingRules.STRAY_CLOSE_TICKS;
		return true;
	}

	/** One tick of the showing strays; true when one closed. */
	boolean closeStrays() {
		if (strays == 0L) return false;
		boolean changed = false;
		for (int cell = 0; cell < strayTicks.length; cell++) {
			if ((strays & (1L << cell)) == 0L) continue;
			if (--strayTicks[cell] <= 0) {
				strays &= ~(1L << cell);
				changed = true;
			}
		}
		return changed;
	}

	/** Moves on to the next layer with nothing of it open. */
	void advance() {
		layer++;
		opened = 0L;
		strays = 0L;
		waiting = null;
	}

	ScarCarveStatePacket state(int carvedLayers) {
		return new ScarCarveStatePacket(true, scarId, layer, carvedLayers, opened, strays, yaw0, pitch0, ItemStack.EMPTY);
	}
}

package com.vincenthuto.hemomancy.client.render.world.scarcarve;

import javax.annotation.Nullable;

import com.vincenthuto.hemomancy.client.data.ScarCarveClientData;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * The carve's sounds once the view is out (2026-11-29). The camera hangs over the brain, far from the body, so a sound
 * placed in the world would reach the listener faint; these play unplaced, to the owner only, from what the server
 * last sent: the blade dragging while cells open, a stray, a layer burning shut, and the finished scar. The opening and
 * a carve finished without a cut are voiced by the server where the body stands.
 */
final class ScarCarveSounds {
	private static final int CELLS = 64;
	/** Ticks between two blade drags while cells keep opening. */
	private static final int DRAG_TICKS = 4;
	/** Ticks after a carve closes to wait for the scar to show as known before it counts as a withdrawal. */
	private static final int COMPLETE_WAIT_TICKS = 10;

	private static boolean wasActive;
	@Nullable
	private static ResourceLocation lastScar;
	@Nullable
	private static ResourceLocation closedScar;
	private static int closedWait;
	private static int dragCooldown;

	private ScarCarveSounds() {
	}

	/**
	 * One client tick, after {@link ScarCarveClientData#tick()}; {@code worldTicks} false under {@code /tick freeze},
	 * when the carve's own clock stands still and its fresh cuts would read fresh again.
	 */
	static void tick(Minecraft mc, boolean worldTicks) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			reset();
			return;
		}
		boolean active = ScarCarveClientData.isActive();
		if (active) {
			lastScar = ScarCarveClientData.scarId();
			closedScar = null;
			if (worldTicks) cuts(mc);
		} else if (wasActive && lastScar != null) {
			closedScar = lastScar;
			closedWait = COMPLETE_WAIT_TICKS;
		}
		wasActive = active;
		if (closedScar != null) {
			if (HemoCapabilityAccess.getScarState(player).knowsCerebralScar(closedScar)) {
				play(SoundInit.SCAR_CARVING_COMPLETE.get(), 1.0F);
				closedScar = null;
			} else if (--closedWait <= 0) {
				closedScar = null;
			}
		}
	}

	private static void cuts(Minecraft mc) {
		if (dragCooldown > 0) dragCooldown--;
		boolean cut = false;
		boolean stray = false;
		for (int cell = 0; cell < CELLS; cell++) {
			if (ScarCarveClientData.cutAge(cell) == 1L) cut = true;
			if (ScarCarveClientData.strayAge(cell) == 1L) stray = true;
		}
		if (stray) play(SoundInit.SCAR_CARVING_STRAY.get(), 0.95F + mc.level.random.nextFloat() * 0.1F);
		if (cut && dragCooldown == 0) {
			play(SoundInit.SCAR_CARVING_BLADE_DRAG.get(), 0.9F + mc.level.random.nextFloat() * 0.2F);
			dragCooldown = DRAG_TICKS;
		}
		if (ScarCarveClientData.layerClosedAge() == 1L) play(SoundInit.SCAR_CARVING_LAYER_CLOSE.get(), 1.0F);
	}

	private static void play(SoundEvent event, float pitch) {
		Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(event.getLocation(), SoundSource.PLAYERS,
				1.0F, pitch, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0.0D, 0.0D,
				0.0D, true));
	}

	/** Logout, level unload or a missing player: nothing carries over. */
	static void reset() {
		wasActive = false;
		lastScar = null;
		closedScar = null;
		closedWait = 0;
		dragCooldown = 0;
	}
}

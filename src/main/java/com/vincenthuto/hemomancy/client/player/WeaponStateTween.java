package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * How far a weapon-art weapon's change of state has run, from the game time its stack was stamped when the state
 * changed ({@code hemomancy:weapon_state_changed}), on the level clock (so it freezes under {@code /tick freeze}). The
 * extension runs evenly; the weapon's own pose class shapes the motion, so a change back plays the first one in reverse.
 */
public final class WeaponStateTween {
	private WeaponStateTween() {
	}

	/** The drawn extension, 0 to 1, of a stack whose state is now {@code target} (0 or 1). */
	public static float extension(ItemStack stack, float target, int ticks, float partialTick) {
		Long changed = stack.get(DataComponentInit.WEAPON_STATE_CHANGED.get());
		var level = Minecraft.getInstance().level;
		if (changed == null || level == null || ticks <= 0) return target;
		float t = (float) Mth.clamp((AnimationTime.gameTime(level, (double) partialTick) - changed) / ticks, 0, 1);
		return target >= .5F ? t : 1 - t;
	}
}

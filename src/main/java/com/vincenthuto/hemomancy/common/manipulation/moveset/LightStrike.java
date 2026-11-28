package com.vincenthuto.hemomancy.common.manipulation.moveset;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** A kit's left click in the weapon grip: the whip tap, or a family's own light strike. */
public interface LightStrike {
	/** Both sides: whether a click would strike with this now. Decidable from what the client sees. */
	boolean wants(Player player);

	/** Server: one strike, paid through its own owner. False means "not mine": the base strike is tried next. */
	boolean strike(ServerPlayer player);
}

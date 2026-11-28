package com.vincenthuto.hemomancy.common.manipulation.moveset;

import net.minecraft.world.entity.player.Player;

/**
 * A held kit move (a guard, a heavy) that can decline for a condition says why here (the owner's decision, 2026-11-27):
 * implemented by the move's own Sculpting, in its own package, by the same rule its claim and admission use. The moveset
 * asks it for the HUD each tick and for the plain block's look on a client ({@link GuardService#guarding}); the dispatcher
 * never does. A guard Sculpting that does not implement it is ready whenever it claims the aim and otherwise reads as
 * having nothing to take. Safe on both sides.
 */
public interface HeldReadiness {
	/**
	 * Whether the move answers now for {@code player}. {@code claimsAim} is whether its Sculpting claims what the player
	 * aims at now (the dispatcher's own claim, read once by the moveset); a move that cannot answer without it says why.
	 */
	MoveReadiness readiness(Player player, boolean claimsAim);
}

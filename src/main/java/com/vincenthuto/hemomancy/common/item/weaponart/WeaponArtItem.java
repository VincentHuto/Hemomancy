package com.vincenthuto.hemomancy.common.item.weaponart;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * An item whose swings are weapon-art moves: the server plays each move, picks its targets and chains the combo
 * ({@code WeaponArtService}). The weapon's state (a mode, unleashed or tame) picks its {@link #moveset}.
 */
public interface WeaponArtItem {
	WeaponMoveset moveset(ItemStack stack);

	/** A digging weapon aimed at a block mines it instead of swinging. */
	default boolean digs(ItemStack stack) {
		return false;
	}

	/**
	 * Whether holding the attack button keeps striking: the client presses the next light as soon as the one playing has
	 * struck, so the server queues it to start when it ends (paced like any press).
	 */
	default boolean repeatsWhileHeld(ItemStack stack) {
		return false;
	}

	/** Whether the flick key changes this weapon's state (a mode switch) rather than doing what it does elsewhere. */
	default boolean togglesOnFlick(ItemStack stack) {
		return false;
	}

	/** Changes the weapon's state on the server; called only when {@link #togglesOnFlick} answers true. */
	default void toggleState(ServerPlayer player, ItemStack stack) {
	}

	/** How long a change of state takes to animate; no move starts until it is over. */
	default int stateTransitionTicks(ItemStack stack) {
		return 0;
	}

	/** The channel finished (its full hold was reached): the weapon's buff takes hold. Server only. */
	default void channelled(ServerPlayer player, ItemStack stack) {
	}

	/** Flat damage a move's hit adds against {@code target} (a buff's), applied with the move's own multiplier. */
	default float strikeBonus(ServerPlayer player, ItemStack stack, LivingEntity target) {
		return 0;
	}

	/**
	 * The attack button went down with this weapon: true when the weapon takes the press for something of its own (the
	 * Living Harpoon reels its thrown head home), so no light stroke starts. Server only; asked before any stroke.
	 */
	default boolean claimsPress(ServerPlayer player, ItemStack stack) {
		return false;
	}

	/**
	 * Whether {@link #claimsPress} would take a press now, asked on the presser's own client so it does not guess at a
	 * stroke the server will not play. Safe on both sides.
	 */
	default boolean wouldClaimPress(Player player, ItemStack stack) {
		return false;
	}

	/** A move began on the server (a sound, a buff's ground flame). */
	default void moveStarted(ServerPlayer player, ItemStack stack, WeaponMove move) {
	}

	/** A move's strike window opened this tick (its first strike tick). */
	default void strikeOpened(ServerPlayer player, ItemStack stack, WeaponMove move) {
	}

	/**
	 * A move's hit landed on {@code target} (the Living Harpoon's whale sin). Called once per body after the strike's loop
	 * over bodies has ended, so the item may remove itself from the hand here. Server only.
	 */
	default void struck(ServerPlayer player, ItemStack stack, LivingEntity target) {
	}
}

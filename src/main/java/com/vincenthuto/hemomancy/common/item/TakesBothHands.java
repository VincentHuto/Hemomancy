package com.vincenthuto.hemomancy.common.item;

import net.minecraft.world.item.ItemStack;

/**
 * An item that, in some state, takes both of its wielder's hands. While it answers true in the main hand the off-hand
 * item stays where it is but is hidden and cannot be used ({@link TwoHandLock}); nothing ever moves or drops it.
 */
public interface TakesBothHands {
	boolean takesBothHands(ItemStack stack);

	/**
	 * Whether, while it takes both hands, the client draws a copy of this stack in the busy off hand (a pair worn one on
	 * each hand) rather than hiding that hand's item. Only a look: the off-hand slot is untouched either way.
	 */
	default boolean mirroredInOffHand(ItemStack stack) {
		return false;
	}
}

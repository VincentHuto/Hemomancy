package com.vincenthuto.hemomancy.common.item;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The two-hand lock (2026-11-30, the owner's option C): while the main hand holds a {@link TakesBothHands} item that
 * answers true, the off hand is busy. Its item stays in its slot, hidden and unusable, and comes back untouched when the
 * lock lifts. Read from the main hand every time and never stored, so a slot change, a drop or a change of state ends
 * it at once. Passive off-hand items (a totem, a map) keep working: the hand is busy, not emptied.
 */
public final class TwoHandLock {
	/** Off-hand items that never take a click: a weapon whose heavy defers to a usable off hand still swings past them. */
	public static final TagKey<Item> PASSIVE_OFFHAND = ItemTags.create(Hemomancy.rloc("passive_offhand"));

	private TwoHandLock() {
	}

	public static boolean locked(LivingEntity entity) {
		ItemStack main = entity.getMainHandItem();
		return main.getItem() instanceof TakesBothHands both && both.takesBothHands(main);
	}

	/** Whether the lock holds and the main-hand item is drawn again in the busy off hand ({@link TakesBothHands#mirroredInOffHand}). */
	public static boolean mirrored(LivingEntity entity) {
		ItemStack main = entity.getMainHandItem();
		return main.getItem() instanceof TakesBothHands both && both.takesBothHands(main) && both.mirroredInOffHand(main);
	}

	/** Lowers an off-hand use already running (a raised shield, a drawn bow) once the lock holds. */
	public static void releaseOffHand(LivingEntity entity) {
		if (locked(entity) && entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.OFF_HAND) {
			entity.stopUsingItem();
		}
	}

	/** Whether an off-hand stack is empty or one that never takes a click. */
	public static boolean passiveOffhand(ItemStack stack) {
		return stack.isEmpty() || stack.is(PASSIVE_OFFHAND);
	}
}

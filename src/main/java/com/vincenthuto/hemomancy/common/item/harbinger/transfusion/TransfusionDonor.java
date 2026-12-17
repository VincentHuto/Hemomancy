package com.vincenthuto.hemomancy.common.item.harbinger.transfusion;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** An item that carries one kind's blood to a Transfusion Chair: the Vellum Transfusion Sac and the Engorged Tick. */
public interface TransfusionDonor {
	/** The kind whose blood {@code stack} carries, or null when it carries none. */
	@Nullable
	ResourceLocation kind(ItemStack stack);

	/** How much of what {@code stack} carries is fit to drip at {@code now}. */
	double freshMl(ItemStack stack, long now);

	/** Brings {@code stack} to {@code now}, takes {@code ml} of its fresh blood and clears its kind once it is empty. */
	void drain(ItemStack stack, double ml, long now);
}

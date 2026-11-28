package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * A Living Staff weapon form's memory (weapon forms in the moveset, 2026-11-28): known, never equipped, and never cast.
 * G flicks the form of the Temper set at the Staff Cradle out of the Staff ({@code FormFlick}); this memory is only
 * what says the player has learned it.
 */
public class StaffWeaponFormManip extends BloodManipulation {
	private final DeferredHolder<Item, Item> formItem;

	public StaffWeaponFormManip(String name, DeferredHolder<Item, Item> formItem, double alignLevel,
			double xpCost, EnumManipulationRank rank, EnumBloodTemper temper, EnumVeinSections section) {
		super(name, 0, alignLevel, xpCost, EnumManipulationType.QUICK, rank, temper, section);
		this.formItem = formItem;
	}

	/** A form is flicked with G, never cast. */
	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItemMainhand, float chargeTicks) {
		return false;
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
	}

	public DeferredHolder<Item, Item> getFormItem() {
		return formItem;
	}

	/** A form's memory casts nothing: it burns no Temper (the flick burns its own). */
	@Override
	public boolean chargesTemper() {
		return false;
	}
}

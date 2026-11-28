package com.vincenthuto.hemomancy.common.item.harbinger.armor;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class EdaciousBloodLustArmorItem extends AbstractSpecialBloodLustArmorItem {
	public EdaciousBloodLustArmorItem(Holder<ArmorMaterial> materialIn, Type slot) {
		super(materialIn, slot, "edacious_blood_lust");
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
		super.appendHoverText(stack, context, tooltip, flagIn);
		tooltip.add(Component.translatable("tooltip.hemomancy.edacious_set_bonus").withStyle(ChatFormatting.DARK_RED));
	}
}

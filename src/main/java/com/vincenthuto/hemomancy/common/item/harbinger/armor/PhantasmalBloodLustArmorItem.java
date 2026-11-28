package com.vincenthuto.hemomancy.common.item.harbinger.armor;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorMaterial;

public class PhantasmalBloodLustArmorItem extends AbstractSpecialBloodLustArmorItem {
	public PhantasmalBloodLustArmorItem(Holder<ArmorMaterial> materialIn, Type slot) {
		super(materialIn, slot, "phantasmal_blood_lust");
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> tooltip, TooltipFlag flagIn) {
		super.appendHoverText(stack, context, tooltip, flagIn);
		tooltip.add(Component.translatable("tooltip.hemomancy.phantasmal_set_bonus").withStyle(ChatFormatting.DARK_RED));
	}
}

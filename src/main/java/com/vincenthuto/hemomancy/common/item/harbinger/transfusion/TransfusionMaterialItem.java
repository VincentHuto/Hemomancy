package com.vincenthuto.hemomancy.common.item.harbinger.transfusion;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A plain item of the transfusion line (Hollow Hide, Insatiate Vellum, the Titration Cannula) that carries one line of
 * its own under its name, from its {@code .tooltip} key.
 */
public class TransfusionMaterialItem extends Item {
	public TransfusionMaterialItem(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
	}
}

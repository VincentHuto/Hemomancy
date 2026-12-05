package com.vincenthuto.hemomancy.common.item.harbinger.tool;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * The Crasis Gauge's face before it is set (2026-12-04): vivianite glass cut eight ways, each cut seeded at the rim
 * with the enzyme across from its own Temper, so blood hunting its contrary runs into the cut that names its lean.
 */
public class CrasisLensItem extends Item {
	public CrasisLensItem(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable("item.hemomancy.crasis_lens.tooltip").withStyle(ChatFormatting.DARK_GRAY));
	}
}

package com.vincenthuto.hemomancy.common.item.harbinger.scar;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Driven into the owner's Arbor of Will, it cracks their Chamber's sky for good and is spent; the Arbor's own use
 * ({@code ArborOfWillEntity.interact}) runs the planting through {@code MindSpikePlanting}. Used anywhere else it does
 * nothing.
 */
public class ItemMindSpike extends Item {

	public ItemMindSpike(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable("item.hemomancy.mind_spike.tooltip").withStyle(ChatFormatting.GRAY));
	}
}

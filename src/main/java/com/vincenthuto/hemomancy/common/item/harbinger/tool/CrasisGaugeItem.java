package com.vincenthuto.hemomancy.common.item.harbinger.tool;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.equipment.HarbingerEquipmentType;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.equipment.IHarbingerEquipment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Worn in the Scarlet Vanity's gauge slot, a bracer on the off wrist that reads the humoral constitution (2026-12-03). */
public class CrasisGaugeItem extends Item implements IHarbingerEquipment {
	public CrasisGaugeItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	@Override
	public HarbingerEquipmentType getHarbingerEquipmentType() {
		return HarbingerEquipmentType.GAUGE;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable("item.hemomancy.crasis_gauge.tooltip").withStyle(ChatFormatting.DARK_GRAY));
	}
}

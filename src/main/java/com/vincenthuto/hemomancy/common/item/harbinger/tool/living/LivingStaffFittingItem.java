package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A model-changing fitting for the Living Staff's head, seated at the Staff Cradle, where it is stored on the Staff
 * ({@link LivingStaffFittingHelper}). Cosmetic: it does nothing else.
 */
public class LivingStaffFittingItem extends Item {
	private final int staffVisualId;

	public LivingStaffFittingItem(Properties properties, int staffVisualId) {
		super(properties.stacksTo(1));
		this.staffVisualId = staffVisualId;
	}

	public int getStaffVisualId() {
		return staffVisualId;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable("item.hemomancy.living_staff_fitting.tooltip")
				.withStyle(ChatFormatting.DARK_GRAY));
	}
}

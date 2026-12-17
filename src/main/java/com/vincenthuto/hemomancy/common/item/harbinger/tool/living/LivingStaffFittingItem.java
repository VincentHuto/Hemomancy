package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * A fitting for the Living Staff's head, seated at the Staff Cradle, where it is stored on the Staff
 * ({@link LivingStaffFittingHelper}). It changes the Staff's look and may declare one {@link FittingBonus}.
 */
public class LivingStaffFittingItem extends Item {
	private final int staffVisualId;
	@Nullable
	private final FittingBonus bonus;

	public LivingStaffFittingItem(Properties properties, int staffVisualId) {
		this(properties, staffVisualId, null);
	}

	public LivingStaffFittingItem(Properties properties, int staffVisualId, @Nullable FittingBonus bonus) {
		super(properties.stacksTo(1));
		this.staffVisualId = staffVisualId;
		this.bonus = bonus;
	}

	public int getStaffVisualId() {
		return staffVisualId;
	}

	/** What this fitting does while seated, beyond its look; empty for a fitting that only changes the look. */
	public Optional<FittingBonus> bonus() {
		return Optional.ofNullable(bonus);
	}

	/** A fitting with a bonus says what it does in its own line; the rest share the look-only line. */
	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		String key = bonus == null ? "item.hemomancy.living_staff_fitting.tooltip" : getDescriptionId() + ".tooltip";
		tooltip.add(Component.translatable(key).withStyle(ChatFormatting.DARK_GRAY));
	}
}

package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Dead Pledge — Mortem Summa (blood moveset, stage 3). Its home is the school's guard, the held pledge
 * ({@link DeadPledgeSculpting}); pinned, its R cast opens the same pledge for a shorter window with nothing held, so a
 * caster whose Staff is planted can still pledge, and can fight while pledged: the blows they deal to the afflicted then
 * redeem what they owe. The cast's blood covers its whole window. Refused while a pledge is open or the re-raise wait runs.
 */
public class DeadPledgeManip extends BloodManipulation {
	public DeadPledgeManip(String name, double cost, double alignLevel, double xpCost, EnumManipulationType type,
			EnumManipulationRank rank, EnumBloodTemper temper, EnumVeinSections section) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
	}

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItem, float ticks) {
		if (!player.level().isClientSide && (DeadPledgeTally.isOpen(player) || DeadPledgeTally.lockedOut(player))) {
			player.displayClientMessage(Component.translatable("message.hemomancy.dead_pledge.not_again").withStyle(ChatFormatting.DARK_RED),
					true);
			return false;
		}
		return super.canPerformAction(player, heldItem, ticks);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
		if (player instanceof ServerPlayer caster) DeadPledgeTally.open(caster, DeadPledgeTally.Kind.CAST);
	}
}

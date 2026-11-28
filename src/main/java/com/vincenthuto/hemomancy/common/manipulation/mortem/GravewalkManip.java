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
 * Gravewalk — Mortem Summa (blood moveset, stage 3). Its home is the school's movement key ({@link GravewalkStrike});
 * pinned, its R cast runs the same walk along the look, paid whole by the cast and holding nothing, so it rises at the
 * passage's end. Refused before payment off sturdy ground, in water, or while a walk runs.
 */
public class GravewalkManip extends BloodManipulation {
	public GravewalkManip(String name, double cost, double alignLevel, double xpCost, EnumManipulationType type,
			EnumManipulationRank rank, EnumBloodTemper temper, EnumVeinSections section) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
	}

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItem, float ticks) {
		if (!player.level().isClientSide && (GravewalkPassages.walking(player)
				|| !GravewalkRules.takesPress(player.onGround(), player.isInLiquid(), GravewalkPassages.sturdyFooting(player), true))) {
			player.displayClientMessage(Component.translatable("message.hemomancy.gravewalk.no_ground").withStyle(ChatFormatting.DARK_RED),
					true);
			return false;
		}
		return super.canPerformAction(player, heldItem, ticks);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
		if (player instanceof ServerPlayer walker) GravewalkPassages.start(walker, walker.getLookAngle(), 1.0D, false, false);
	}
}

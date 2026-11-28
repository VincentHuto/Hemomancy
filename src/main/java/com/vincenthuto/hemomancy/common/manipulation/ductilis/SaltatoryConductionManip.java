package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Saltatory Conduction, Ductilis Summa (blood moveset, stage 3): the nerve's own word for a signal that leaps node to
 * node along myelin. Its home is the school's movement key, the signal run ({@link SaltatoryRun}): with a Neurotic
 * memory active the press carries the caster as a signal along their charge, through each charged body and out past it.
 * Pinned, its R cast rides one leg of the run to the charged body nearest the look, with or without the Staff, sharing
 * the key's cooldown; the pin does not chain. Refused before payment when there is no clear leg to a charged body.
 */
public class SaltatoryConductionManip extends BloodManipulation {
	public SaltatoryConductionManip(String name, double cost, double alignLevel, double xpCost, EnumManipulationType type,
			EnumManipulationRank rank, EnumBloodTemper temper, EnumVeinSections section) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
	}

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItem, float ticks) {
		if (player instanceof ServerPlayer server && !SaltatoryRun.hasNode(server)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.saltatory_conduction.no_node"), true);
			return false;
		}
		return super.canPerformAction(player, heldItem, ticks);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
		if (player instanceof ServerPlayer server) SaltatoryRun.single(server);
	}
}

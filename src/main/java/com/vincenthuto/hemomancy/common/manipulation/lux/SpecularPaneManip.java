package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.VerbsOnlyManip;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Specular Pane — Lux Summa (blood moveset, stage 3). Its only home is the school's guard: sneak and hold in the weapon
 * grip, or with the Living Spear out, and a kite of light hardens before the forearm that returns what is thrown at the
 * caster ({@link SpecularPaneSculpting}). It has nothing to cast on R: the press says so and costs nothing, as a memory
 * that works only through the moveset does.
 */
public class SpecularPaneManip extends VerbsOnlyManip {
	public SpecularPaneManip(String name, double alignLevel, EnumManipulationRank rank, EnumBloodTemper temper,
			EnumVeinSections section) {
		super(name, alignLevel, rank, temper, section);
	}

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItemMainhand, float chargeTicks) {
		player.displayClientMessage(Component.translatable("message.hemomancy.specular_pane.guard_only")
				.withStyle(ChatFormatting.GRAY), true);
		return false;
	}
}

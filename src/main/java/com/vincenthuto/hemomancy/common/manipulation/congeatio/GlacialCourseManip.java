package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Glacial Course — Congeatio Summa (blood moveset, stage 3). Its home is the school's movement key, the slide
 * ({@link GlacialCourseMove}); pinned, its R cast is the rime bridge: a strip of Frozen Cruor three wide, up to twelve
 * cells along the look at the feet's level, over air and water only, standing thirty seconds, a bridge a whole party can
 * use long after its caster has gone. Laid as the caster's own block edits. Refused before payment when the first cell
 * ahead is neither air nor water: a bridge starts from an edge.
 */
public class GlacialCourseManip extends BloodManipulation {
	public GlacialCourseManip(String name, double cost, double alignLevel, double xpCost, EnumManipulationType type,
			EnumManipulationRank rank, EnumBloodTemper temper, EnumVeinSections section) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
	}

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItem, float ticks) {
		BlockPos start = GlacialCourseRules.bridgeStart(player.blockPosition(), player.getLookAngle());
		if (start == null || !bridgeable(player.level().getBlockState(start))) {
			player.displayClientMessage(Component.translatable("message.hemomancy.glacial_course.no_edge"), true);
			return false;
		}
		return super.canPerformAction(player, heldItem, ticks);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
		if (!(player instanceof ServerPlayer caster)) return;
		int laid = 0;
		for (BlockPos cell : GlacialCourseRules.bridge(player.blockPosition(), player.getLookAngle())) {
			if (!bridgeable(world.getBlockState(cell))) continue;
			if (TemporaryIceManager.placeFor(caster, cell, BlockInit.frozen_cruor.get().defaultBlockState(),
					GlacialCourseRules.BRIDGE_TICKS)) laid++;
		}
		if (laid > 0) {
			world.playSound(null, player.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.9F, 0.6F);
		}
	}

	/** A cell the bridge may take: open air or a water source; never lava, never anything else. */
	static boolean bridgeable(BlockState state) {
		return state.isAir() || (state.is(Blocks.WATER) && state.getFluidState().isSource());
	}
}

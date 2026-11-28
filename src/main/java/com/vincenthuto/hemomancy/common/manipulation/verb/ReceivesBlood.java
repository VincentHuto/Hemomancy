package com.vincenthuto.hemomancy.common.manipulation.verb;

import com.vincenthuto.hemomancy.common.block.harbinger.BlockBloodEndpoint;
import com.vincenthuto.hemomancy.common.block.harbinger.BlockBloodInteractions;
import com.vincenthuto.hemomancy.common.recipe.BloodStructureRecipe;
import com.vincenthuto.hemomancy.common.recipe.CardinalRiteRecipe;
import com.vincenthuto.hemomancy.common.rite.structure.BloodCraftingPatternBlockRules;
import com.vincenthuto.hemomancy.common.tile.ProjectedBloodSink;
import com.vincenthuto.hemomancy.common.util.PatternOrigins;
import com.vincenthuto.hemomancy.common.world.ground.GroundNetwork;
import com.vincenthuto.hutoslib.math.MultiblockPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The one rule for what receives blood (blood moveset, stage 2): a block the plain verb feeds or draws as
 * infrastructure. A tank, a sink or a machine, a blood endpoint (the Iron Brazier), a cauldron or Condenser, the ground
 * network's marks, and a Blood Structure's or a Working craft's frame waiting to be fed. Not an infusion input, water, a
 * sapling or bare ground. No memory takes such a block unasked; feeding the craft comes before a memory's trick. Read by
 * {@link SculptingDispatcher}, the preview and the Sculptings that stay off such blocks; decidable on both sides
 * ({@code SculptingGuardrailTest}).
 */
public final class ReceivesBlood {
	private ReceivesBlood() {
	}

	/**
	 * Whether the block at {@code pos} receives blood. {@code player} is the one pouring; what receives blood does not
	 * depend on who pours today.
	 */
	public static boolean test(Level level, BlockPos pos, Player player) {
		BlockState state = level.getBlockState(pos);
		if (state.is(Blocks.CAULDRON) || level.getBlockEntity(pos) instanceof ProjectedBloodSink) return true;
		// Every endpoint takes the plain pour, lit or not: an unlit Iron Brazier is lit by it.
		if (state.getBlock() instanceof BlockBloodEndpoint) return true;
		if (BlockBloodInteractions.isBloodInteractionBlock(level, pos)) return true;
		return structureFrame(level, pos, state) || workingFrame(level, pos, state);
	}

	/** {@link #test(Level, BlockPos, Player)} at a struck face, which also finds the ground network's marks on it. */
	public static boolean test(Level level, VerbTarget.Block block, Player player) {
		return test(level, block.pos(), player) || GroundNetwork.takesProjection(level, block.hit());
	}

	/** A Blood Structure's frame the structure feed would take: its hit block, inside a placement of its pattern. */
	private static boolean structureFrame(Level level, BlockPos pos, BlockState state) {
		for (BloodStructureRecipe recipe : BloodStructureRecipe.getAllRecipes(level)) {
			if (recipe.isUnstained() || recipe.getHitBlock() == null || !state.is(recipe.getHitBlock())) continue;
			if (covers(recipe.getPattern(), level, pos)) return true;
		}
		return false;
	}

	/** A Working craft's frame, which its rite raises and a pour only hints at. */
	private static boolean workingFrame(Level level, BlockPos pos, BlockState state) {
		for (CardinalRiteRecipe recipe : CardinalRiteRecipe.getAllRecipes(level)) {
			if (!recipe.isWorkingCraft() || recipe.getSubject() == null
					|| !BloodCraftingPatternBlockRules.patternMayContainBlock(recipe.getSubject(), state)) continue;
			if (covers(recipe.getSubject(), level, pos)) return true;
		}
		return false;
	}

	private static boolean covers(MultiblockPattern pattern, Level level, BlockPos pos) {
		var blockPattern = pattern.getBlockPattern();
		return PatternOrigins.scanAround(blockPattern, level, pos,
				match -> PatternOrigins.contains(match, blockPattern, pos)) != null;
	}
}

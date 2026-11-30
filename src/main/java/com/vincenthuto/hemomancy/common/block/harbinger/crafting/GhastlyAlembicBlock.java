package com.vincenthuto.hemomancy.common.block.harbinger.crafting;

import com.vincenthuto.hemomancy.common.brewing.AlembicTier;

import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.mojang.serialization.MapCodec;
import com.vincenthuto.hemomancy.common.block.shared.IMultiBlock;
import com.vincenthuto.hemomancy.common.block.shared.WaterloggedBlockSupport;
import com.vincenthuto.hemomancy.common.init.BlockEntityInit;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.tile.shared.FillerBlockEntity;
import net.minecraft.core.component.DataComponents;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.GhastlyAlembicBlockEntity;
import net.minecraft.world.item.ItemStack;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import com.vincenthuto.hutoslib.common.network.VanillaPacketDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GhastlyAlembicBlock extends BaseEntityBlock implements EntityBlock, IMultiBlock, SimpleWaterloggedBlock {
	public static final MapCodec<GhastlyAlembicBlock> CODEC = simpleCodec(GhastlyAlembicBlock::new);
	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final ParticleColor DISTILLATE = new ParticleColor(70, 6, 14);
	private static final ParticleColor VAPOUR = new ParticleColor(214, 196, 204);
	private static final ParticleColor SOOT = new ParticleColor(46, 30, 34);


	public GhastlyAlembicBlock(BlockBehaviour.Properties props) {
		super(props);
		this.registerDefaultState(
				this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(WATERLOGGED, false)
						.setValue(StationTierProperty.STAGE, 0));
	}

	@Override
	public BlockPos[] getFillerOffsets() {
		return AlembicGeometry.cells(2, Direction.NORTH).keySet().stream()
				.filter(offset -> !offset.equals(BlockPos.ZERO)).toArray(BlockPos[]::new);
	}

	public static boolean hasSpace(Level level, BlockPos pos, BlockState state) {
		for (BlockPos offset : AlembicGeometry.cells(StationTierProperty.stage(state), state.getValue(FACING)).keySet()) {
			BlockPos cell = pos.offset(offset);
			if (level.isOutsideBuildHeight(cell) || !level.getWorldBorder().isWithinBounds(cell) || !level.hasChunkAt(cell)) return false;
			if (offset.equals(BlockPos.ZERO)) continue;
			if (!level.getBlockState(cell).canBeReplaced() && !ownsFiller(level, cell, pos)) return false;
		}
		return true;
	}

	private static boolean ownsFiller(BlockGetter level, BlockPos cell, BlockPos controller) {
		return level.getBlockState(cell).is(BlockInit.filler_block.get())
				&& level.getBlockEntity(cell) instanceof FillerBlockEntity filler
				&& controller.equals(filler.getMainBlockPos());
	}

	@Override
	public void placeFillers(Level level, BlockPos pos, BlockState state) {
		if (level.isClientSide || !hasSpace(level, pos, state)) return;
		for (BlockPos offset : AlembicGeometry.cells(StationTierProperty.stage(state), state.getValue(FACING)).keySet()) {
			if (offset.equals(BlockPos.ZERO)) continue;
			BlockPos cell = pos.offset(offset);
			if (ownsFiller(level, cell, pos)) continue;
			boolean waterlogged = level.getFluidState(cell).getType() == Fluids.WATER;
			level.setBlock(cell, BlockInit.filler_block.get().defaultBlockState()
					.setValue(WATERLOGGED, waterlogged), Block.UPDATE_CLIENTS);
			if (level.getBlockEntity(cell) instanceof FillerBlockEntity filler) {
				filler.setMainBlockPos(pos);
				level.sendBlockUpdated(cell, level.getBlockState(cell), level.getBlockState(cell), Block.UPDATE_ALL);
			}
		}
	}

	@Override
	public void removeFillers(Level level, BlockPos pos) {
		for (BlockPos cell : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 2, 1))) {
			if (ownsFiller(level, cell, pos)) unlinkFiller(level, cell);
		}
	}

	/** Drops this machine's fillers outside its current footprint, e.g. cells an older model reserved. */
	public static void pruneFillers(Level level, BlockPos pos, BlockState state) {
		var cells = AlembicGeometry.cells(StationTierProperty.stage(state), state.getValue(FACING));
		for (BlockPos cell : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 2, 1))) {
			if (!cells.containsKey(cell.subtract(pos)) && ownsFiller(level, cell, pos)) unlinkFiller(level, cell);
		}
	}

	private static void unlinkFiller(Level level, BlockPos cell) {
		boolean waterlogged = level.getBlockState(cell).getValue(WATERLOGGED);
		((FillerBlockEntity) level.getBlockEntity(cell)).setMainBlockPos(null);
		level.setBlockAndUpdate(cell, waterlogged ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
	}

	public static VoxelShape partShape(BlockState state, BlockPos offset) {
		return AlembicGeometry.shape(StationTierProperty.stage(state), state.getValue(FACING), offset);
	}

	@Override
	public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.empty();
	}

	@Override
	public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}

	@Override
	public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1.0F;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return partShape(state, BlockPos.ZERO);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		return partShape(state, BlockPos.ZERO);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (!state.getValue(LIT)) return;
		// Every point below is an AlembicGeometry anchor read from the painted stage art, turned to this facing.
		int stage = StationTierProperty.stage(state);
		Direction facing = state.getValue(FACING);
		float[] sand = AlembicGeometry.SAND[stage];

		// Bubbling in the cucurbit, heard from the bath.
		if (random.nextDouble() < 0.15) {
			Vec3 bath = AlembicGeometry.at(pos, facing, sand[0], sand[1] + 4, sand[2]);
			level.playLocalSound(bath.x, bath.y, bath.z, SoundInit.STATION_GHASTLY_ALEMBIC_BUBBLE.get(), SoundSource.BLOCKS,
					0.6F, 0.8F + random.nextFloat() * 0.4F, false);
		}

		// The still head weeps: a dark drop leaves one of its blood tears and runs onto the gutter (Ghast tear).
		if (random.nextDouble() < 0.4) {
			float[][] tears = AlembicGeometry.TEARS[stage];
			float[] tear = tears[random.nextInt(tears.length)];
			Vec3 drop = AlembicGeometry.at(pos, facing, tear[0], tear[1] - 0.1, tear[2] - 0.1);
			level.addParticle(HemoParticleData.bloodCell(DISTILLATE), drop.x, drop.y, drop.z, 0.0, -0.01, 0.0);
		}

		// Pale vapour lifts off the hot sand between the glass and the pan lip (Sand).
		double turn = random.nextDouble() * Math.PI * 2;
		double ring = AlembicGeometry.GLASS_RADIUS + 0.25
				+ random.nextDouble() * Math.max(0, sand[3] - AlembicGeometry.GLASS_RADIUS - 0.5);
		Vec3 wisp = AlembicGeometry.at(pos, facing, sand[0] + Math.cos(turn) * ring, sand[1] + 0.1,
				sand[2] + Math.sin(turn) * ring);
		level.addParticle(HemoParticleData.glow(VAPOUR), wisp.x, wisp.y, wisp.z, 0.0, 0.012, 0.0);

		// The worm tub's brine steams faintly as it cools the beak (Tub brine), Condenser and Athanor.
		if (stage > 0 && random.nextDouble() < 0.2) {
			float[] tub = AlembicGeometry.TUB[stage - 1];
			Vec3 steam = AlembicGeometry.at(pos, facing, tub[0] + (random.nextDouble() - 0.5) * tub[3],
					tub[1] + 0.1, tub[2] + (random.nextDouble() - 0.5) * tub[3]);
			level.addParticle(HemoParticleData.glow(VAPOUR), steam.x, steam.y, steam.z, 0.0, 0.008, 0.0);
		}

		if (stage < 2) {
			// Base and Condenser: embers rise from the coals under the trivet (Lit bath and coals).
			if (random.nextDouble() < 0.3) {
				float[] coals = AlembicGeometry.COALS;
				Vec3 ember = AlembicGeometry.at(pos, facing, coals[0] + random.nextDouble() * (coals[3] - coals[0]),
						coals[1], coals[2] + random.nextDouble() * (coals[4] - coals[2]));
				level.addParticle(HemoParticleData.ember(ParticleColor.RED, 2, 0.12f, 120),
						ember.x, ember.y, ember.z, 0.0, 0.015, 0.0);
			}
			return;
		}
		// Athanor: embers drift out through the firebox grate (Firebox back), and the flue smokes (Flue cap).
		if (random.nextDouble() < 0.35) {
			float[] mouth = AlembicGeometry.FIREBOX;
			Vec3 ember = AlembicGeometry.at(pos, facing, mouth[0] + random.nextDouble() * (mouth[2] - mouth[0]),
					mouth[1] + random.nextDouble() * (mouth[3] - mouth[1]), -0.4);
			Vec3 out = AlembicGeometry.at(pos, facing, 8, 0, -8).subtract(AlembicGeometry.at(pos, facing, 8, 0, 8));
			level.addParticle(HemoParticleData.ember(ParticleColor.RED, 2, 0.12f, 120),
					ember.x, ember.y, ember.z, out.x * 0.01, 0.012, out.z * 0.01);
		}
		if (random.nextDouble() < 0.25) {
			float[] flue = AlembicGeometry.FLUE;
			Vec3 smoke = AlembicGeometry.at(pos, facing, flue[0], flue[1] + 0.2, flue[2]);
			level.addParticle(HemoParticleData.darkGlow(SOOT), smoke.x, smoke.y, smoke.z,
					(random.nextDouble() - 0.5) * 0.004, 0.02, (random.nextDouble() - 0.5) * 0.004);
		}
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT, WATERLOGGED, StationTierProperty.STAGE);
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
	}

	public int getLightEmission(BlockState state, BlockGetter world, BlockPos pos) {
		return state.getValue(LIT) ? 8 : 0;
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
				.setValue(WATERLOGGED, WaterloggedBlockSupport.waterloggedForPlacement(context));
		var saved = context.getItemInHand().get(DataComponents.BLOCK_STATE);
		if (saved != null) state = state.setValue(StationTierProperty.STAGE, StationTierProperty.stage(saved.apply(defaultBlockState())));
		return hasSpace(context.getLevel(), pos, state) ? state : null;
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
			BlockEntityType<T> type) {
		return level.isClientSide ? null
				: createTickerHelper(type, BlockEntityInit.ghastly_alembic.get(), GhastlyAlembicBlockEntity::serverTick);
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GhastlyAlembicBlockEntity(pos, state);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
		super.neighborChanged(state, level, pos, block, fromPos, isMoving);
		// Re-check heat when a neighbor changes (e.g. fire placed/removed below)
		if (!level.isClientSide) {
			boolean heated = AlembicTier.fromSaved(StationTierProperty.stage(state)).hasInternalHeat()
					|| !state.getValue(WATERLOGGED) && GhastlyAlembicBlockEntity.isHeatSource(level, pos);
			if (state.getValue(LIT) != heated) {
				level.setBlock(pos, state.setValue(LIT, heated), 3);
			}
		}
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		if (!state.is(newState.getBlock())) {
			BlockEntity be = level.getBlockEntity(pos);
			if (be instanceof GhastlyAlembicBlockEntity alembic) {
				if (level instanceof ServerLevel serverLevel) {
					Containers.dropContents(level, pos, alembic);
					for (ItemStack recovery = alembic.takeHiddenCatalystRecovery(); !recovery.isEmpty();
							recovery = alembic.takeHiddenCatalystRecovery())
						Block.popResource(level, pos, recovery);
					alembic.getRecipesToAwardAndPopExperience(serverLevel, Vec3.atCenterOf(pos));
				}
				level.updateNeighbourForOutputSignal(pos, this);
			}
			if (!level.isClientSide) {
				removeFillers(level, pos);
			}
			super.onRemove(state, level, pos, newState, isMoving);
		}
	}

	protected void openContainer(Level level, BlockPos pos, Player player) {
		BlockEntity be = level.getBlockEntity(pos);
		if (be instanceof GhastlyAlembicBlockEntity te) {
			if (!level.isClientSide) {
				for (ItemStack recovered = te.takeHiddenCatalystRecovery(); !recovered.isEmpty();
						recovered = te.takeHiddenCatalystRecovery()) {
					if (!player.getInventory().add(recovered)) player.drop(recovered, false);
				}
				VanillaPacketDispatcher.dispatchTEToNearbyPlayers(level, pos);
				((ServerPlayer) player).openMenu(te, pos);
			}
		}
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity entity, ItemStack stack) {
		super.setPlacedBy(level, pos, state, entity, stack);
		if (!level.isClientSide) {
			placeFillers(level, pos, state);
		}
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hit) {
		this.openContainer(level, pos, player);
		return InteractionResult.CONSUME;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
			Player player, InteractionHand hand, BlockHitResult hit) {
        if (CreativeStationUpgrades.tryApply(stack, level, pos, player))
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
		this.openContainer(level, pos, player);
		return ItemInteractionResult.SUCCESS;
	}
	@Override
	public FluidState getFluidState(BlockState state) {
		return WaterloggedBlockSupport.fluidState(state);
	}

	@Override
	public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
		if (!state.getValue(WATERLOGGED) && fluidState.getType() == Fluids.WATER) {
			boolean internalHeat = AlembicTier.fromSaved(StationTierProperty.stage(state)).hasInternalHeat();
			level.setBlock(pos, state.setValue(WATERLOGGED, true).setValue(LIT, internalHeat), Block.UPDATE_ALL);
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
			return true;
		}
		return false;
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
			BlockPos pos, BlockPos neighborPos) {
		WaterloggedBlockSupport.scheduleWaterTick(state, level, pos);
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

}

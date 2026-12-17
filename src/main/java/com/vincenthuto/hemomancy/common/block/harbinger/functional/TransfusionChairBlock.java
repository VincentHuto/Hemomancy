package com.vincenthuto.hemomancy.common.block.harbinger.functional;

import com.mojang.serialization.MapCodec;
import com.vincenthuto.hemomancy.common.block.shared.FillerBlock;
import com.vincenthuto.hemomancy.common.block.shared.IMultiBlock;
import com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity;
import com.vincenthuto.hemomancy.common.event.MachineAccessEvents;
import com.vincenthuto.hemomancy.common.init.BlockEntityInit;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionDonor;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionChairBlockEntity;
import com.vincenthuto.hemomancy.common.tile.shared.FillerBlockEntity;
import com.vincenthuto.hemomancy.common.util.HemoTickers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * The Transfusion Chair (temperament transfusion, stage 1): a reclined blood-wood and hematic-iron chair with a Drip
 * Stand at the sitter's right hand. The stand is the chair's one filler, so the machine gate and a break follow it home.
 * A filled Vellum Transfusion Sac or Engorged Tick hangs from the stand's hook, a Titration Cannula lies on the arm
 * board, and the player sits with an empty hand, which opens the chair's screen (using it again while seated reopens
 * it); sneaking with an empty hand takes the bag down first, then the cannula. Every operation is the block entity's,
 * and breaking the chair ends a running drip before it drops what it holds.
 */
public final class TransfusionChairBlock extends BaseEntityBlock implements IMultiBlock {
	public static final MapCodec<TransfusionChairBlock> CODEC = simpleCodec(TransfusionChairBlock::new);
	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

	/** A low recline: the seat, its leg rest and the foot of the back, to the arm boards. */
	private static final VoxelShape SHAPE = Block.box(0.5D, 0.0D, 0.5D, 15.5D, 12.0D, 15.5D);
	/** The stand's bone post. */
	private static final VoxelShape STAND = Block.box(6.5D, 0.0D, 6.5D, 9.5D, 16.0D, 9.5D);
	/** Where the seat entity sits above the chair's floor, in blocks. */
	private static final double SEAT_Y = 0.32D;

	public TransfusionChairBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	/** The Drip Stand's cell: the sitter's right hand, the chair's clockwise side. */
	public static BlockPos standPos(BlockPos chair, Direction facing) {
		return chair.relative(facing.getClockWise());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	// ── The stand ──

	/** The stand's offset for a chair facing north; the render bounds read it, every placement turns it to the facing. */
	@Override
	public BlockPos[] getFillerOffsets() {
		return new BlockPos[] { BlockPos.ZERO.relative(Direction.NORTH.getClockWise()) };
	}

	@Override
	public boolean canPlaceMultiBlock(Level level, BlockPos mainPos) {
		BlockState state = level.getBlockState(mainPos);
		return canPlace(level, mainPos, state.is(this) ? state.getValue(FACING) : Direction.NORTH);
	}

	private static boolean canPlace(Level level, BlockPos chair, Direction facing) {
		BlockPos stand = standPos(chair, facing);
		return level.isInWorldBounds(stand) && level.getBlockState(stand).canBeReplaced();
	}

	@Override
	public void placeFillers(Level level, BlockPos mainPos, BlockState mainState) {
		BlockPos stand = standPos(mainPos, mainState.getValue(FACING));
		level.setBlock(stand, BlockInit.filler_block.get().defaultBlockState().setValue(FillerBlock.WATERLOGGED, false), 3);
		if (level.getBlockEntity(stand) instanceof FillerBlockEntity filler) filler.setMainBlockPos(mainPos);
	}

	@Override
	public void removeFillers(Level level, BlockPos mainPos) {
		BlockState state = level.getBlockState(mainPos);
		removeStand(level, mainPos, state.is(this) ? state.getValue(FACING) : Direction.NORTH);
	}

	private static void removeStand(Level level, BlockPos chair, Direction facing) {
		BlockPos stand = standPos(chair, facing);
		if (level.getBlockState(stand).is(BlockInit.filler_block.get())) {
			level.setBlock(stand, Blocks.AIR.defaultBlockState(), 3);
		}
	}

	@Nullable
	@Override
	public VoxelShape fillerShape(BlockState controller, BlockPos offset) {
		return offset.equals(BlockPos.ZERO.relative(controller.getValue(FACING).getClockWise())) ? STAND : null;
	}

	// ── Placing and breaking ──

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction facing = context.getHorizontalDirection().getOpposite();
		return canPlace(context.getLevel(), context.getClickedPos(), facing) ? defaultBlockState().setValue(FACING, facing) : null;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide) placeFillers(level, pos, state);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && !level.isClientSide) {
			if (level.getBlockEntity(pos) instanceof TransfusionChairBlockEntity chair) {
				chair.stop();
				chair.dropContents();
			}
			for (TransfusionSeatEntity seat : level.getEntitiesOfClass(TransfusionSeatEntity.class, new AABB(pos).inflate(2.0D))) {
				if (seat.isForChair(pos)) seat.discard();
			}
			removeStand(level, pos, state.getValue(FACING));
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	// ── Use ──

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		boolean donor = stack.getItem() instanceof TransfusionDonor;
		boolean cannula = stack.is(ItemInit.titration_cannula.get());
		if (!donor && !cannula) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (level.isClientSide) return ItemInteractionResult.SUCCESS;
		if (!(player instanceof ServerPlayer serverPlayer) || !(level.getBlockEntity(pos) instanceof TransfusionChairBlockEntity chair)) {
			return ItemInteractionResult.CONSUME;
		}
		if (!mayUse(serverPlayer, level, pos)) return ItemInteractionResult.CONSUME;
		if (donor) chair.hang(serverPlayer, stack);
		else chair.fit(serverPlayer, stack);
		return ItemInteractionResult.CONSUME;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide) return InteractionResult.SUCCESS;
		if (!(player instanceof ServerPlayer serverPlayer) || !(level.getBlockEntity(pos) instanceof TransfusionChairBlockEntity chair)) {
			return InteractionResult.CONSUME;
		}
		if (!mayUse(serverPlayer, level, pos)) return InteractionResult.CONSUME;
		if (player.isSecondaryUseActive()) chair.take(serverPlayer);
		else chair.sit(serverPlayer);
		return InteractionResult.CONSUME;
	}

	/** The machine gate, said on the action bar when it refuses. */
	private static boolean mayUse(ServerPlayer player, Level level, BlockPos pos) {
		if (MachineAccessEvents.canUseStation(player, level, pos)) return true;
		player.displayClientMessage(MachineAccessEvents.accessReason(level.getBlockState(pos).getBlock()).copy()
				.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
		return false;
	}

	/** Where a sitter's seat entity stands for the chair at {@code pos}. */
	public static Vec3 seatPosition(BlockPos pos) {
		return new Vec3(pos.getX() + 0.5D, pos.getY() + SEAT_Y, pos.getZ() + 0.5D);
	}

	// ── Shape and render ──

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.empty();
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return true;
	}

	@Override
	protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1.0F;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new TransfusionChairBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide ? null : HemoTickers.create(type, BlockEntityInit.transfusion_chair.get(), TransfusionChairBlockEntity::serverTick);
	}
}

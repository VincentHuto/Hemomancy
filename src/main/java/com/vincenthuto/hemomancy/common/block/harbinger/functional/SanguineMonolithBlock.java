package com.vincenthuto.hemomancy.common.block.harbinger.functional;

import com.vincenthuto.hemomancy.common.block.shared.IMultiBlock;
import com.vincenthuto.hemomancy.common.block.shared.WaterloggedBlockSupport;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.MemoDefinitions;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.DialogueTree;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.MonolithDialogueContext;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.FungalWhisperDialogueTrees;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.SanguineMonolithDialogueTrees;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.dialogue.OpenDialoguePacket;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.SanguineMonolithBlockEntity;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import com.vincenthuto.hemomancy.common.block.shared.LidlessPassageService;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Sanguine Monolith — a craftable guidance block available to players who have
 * reached at least the 5th initiatory degree (Illuminatus). Inspired by the SEELE
 * Monoliths from Neon Genesis Evangelion, it is a tall, dark, rectangular slab
 * that can be "conversed" with to receive hints about what to do next based on
 * the player's current advancement and progression level.
 *
 * From the fifth Degree the Harbinger Vicar steps back from guiding the player;
 * instead, the player crafts and places one of these monoliths to found their
 * own outpost and receive cryptic counsel from it. Only the player who placed a
 * stone may break it.
 */
public class SanguineMonolithBlock extends Block implements EntityBlock, IMultiBlock, SimpleWaterloggedBlock {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	/** The halves have fallen open: the gap admits the owner while the Seed waits, and a break drops nothing. */
	public static final BooleanProperty BROKEN = BooleanProperty.create("broken");
	/** The break: cracks spread over the first eight seconds, the split and fall take the last four. */
	public static final int BREAK_TICKS = 172;
	public static final int CRACK_TICKS = 160;
	/** The 16x32x8 slab, broadside to its facing; the filler above carries its upper half. */
	private static final VoxelShape SHAPE_NS = Block.box(0, 0, 4, 16, 16, 12);
	private static final VoxelShape SHAPE_EW = Block.box(4, 0, 0, 12, 16, 16);
	private static final double SHATTER_PACKET_RADIUS = 64.0;

	/** Filler offsets: 1×2×1 — one filler block above the base. */
	private static final BlockPos[] FILLER_OFFSETS = new BlockPos[] {
			new BlockPos(0, 1, 0)
	};

	/** Minimum initiatory degree required to commune with the monolith. */
	public static final int MIN_DEGREE = 5;

	public SanguineMonolithBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH)
				.setValue(WATERLOGGED, false).setValue(BROKEN, false));
	}

	@Override
	public BlockPos[] getFillerOffsets() {
		return FILLER_OFFSETS;
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		builder.add(FACING, WATERLOGGED, BROKEN);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return partCollision(state, level, pos, context);
	}

	/**
	 * The collision of the base or its filler: the slab, except that a broken stone has an empty gap for the Archon
	 * it admits (the owner, while the Seed waits), so they can step into the void and nobody else can.
	 */
	public VoxelShape partCollision(BlockState controller, BlockGetter level, BlockPos controllerPos, CollisionContext context) {
		if (controller.getValue(BROKEN) && context instanceof EntityCollisionContext entityContext
				&& entityContext.getEntity() instanceof Player player
				&& level.getBlockEntity(controllerPos) instanceof SanguineMonolithBlockEntity stone
				&& stone.admits(player) && LidlessPassageService.mayCross(player)) {
			return Shapes.empty();
		}
		return slab(controller);
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		offerCrossing(state, level, pos, entity);
	}

	/** A body in either cell of a broken stone: the owner is offered the crossing. The filler calls this too. */
	public void offerCrossing(BlockState controller, Level level, BlockPos controllerPos, Entity entity) {
		if (level.isClientSide || !controller.getValue(BROKEN) || !(entity instanceof ServerPlayer player)) return;
		if (level.getBlockEntity(controllerPos) instanceof SanguineMonolithBlockEntity stone && stone.admits(player)) {
			LidlessPassageService.offer(player, stone.portal());
		}
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (state.getValue(BROKEN) && level.getBlockEntity(pos) instanceof SanguineMonolithBlockEntity stone) {
			stone.spillSeed(level);
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
		return slab(state);
	}

	@Override
	public VoxelShape fillerShape(BlockState controller, BlockPos offset) {
		return slab(controller);
	}

	private static VoxelShape slab(BlockState state) {
		return state.getValue(FACING).getAxis() == Direction.Axis.X ? SHAPE_EW : SHAPE_NS;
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
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		Level level = (Level) context.getLevel();
		if (pos.getY() + 1 <= level.getMaxBuildHeight() && canPlaceMultiBlock(level, pos)) {
			return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
					.setValue(WATERLOGGED, WaterloggedBlockSupport.waterloggedForPlacement(context));
		}
		return null;
	}

	@Override
	public FluidState getFluidState(BlockState state) {
		return WaterloggedBlockSupport.fluidState(state);
	}

	@Override
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
			BlockPos pos, BlockPos neighborPos) {
		WaterloggedBlockSupport.scheduleWaterTick(state, level, pos);
		return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state,
			@Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide) {
			placeFillers(level, pos, state);
			if (level.getBlockEntity(pos) instanceof SanguineMonolithBlockEntity be) {
				be.startRise(level.getGameTime());
				level.playSound(null, pos, SoundInit.BLOCK_SANGUINE_MONOLITH_RISE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
				if (placer instanceof Player player) be.setBuilder(player.getUUID());
			}
		}
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		if (!state.is(newState.getBlock())) {
			if (!level.isClientSide) {
				// Whatever removes the husk (a pick on either half, a blast, a command) the Seed is never lost with it.
				if (state.getValue(BROKEN) && level.getBlockEntity(pos) instanceof SanguineMonolithBlockEntity stone) {
					stone.spillSeed(level);
					stone.forgetGateway();
				}
				removeFillers(level, pos);
			}
		}
		super.onRemove(state, level, pos, newState, isMoving);
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirrorIn) {
		return state.rotate(mirrorIn.getRotation(state.getValue(FACING)));
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rot) {
		return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
	}

	@Override
	public void neighborChanged(BlockState state, Level worldIn, BlockPos pos, Block blockIn, BlockPos fromPos,
			boolean isMoving) {
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new SanguineMonolithBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
			BlockEntityType<T> type) {
		return (lvl, pos, st, be) -> {
			if (be instanceof SanguineMonolithBlockEntity monolith) {
				if (lvl.isClientSide) {
					monolith.clientTick();
				} else {
					monolith.tick();
				}
			}
		};
	}

	private InteractionResult handleInteraction(Level worldIn, BlockPos pos, Player player) {
		if (worldIn.isClientSide) {
			return InteractionResult.SUCCESS;
		}
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		if (worldIn.getBlockEntity(pos) instanceof SanguineMonolithBlockEntity stone && (stone.isBreaking() || stone.isBroken())) {
			boolean itsOwner = stone.isBroken() && !stone.seedInside() && serverPlayer.getUUID().equals(stone.owner());
			serverPlayer.displayClientMessage(Component.translatable(itsOwner ? "hemomancy.monolith.gate.hint" : "hemomancy.monolith.dormant"), true);
			return InteractionResult.CONSUME;
		}

		var degree = HemoCapabilityAccess.getInitiatoryDegree(player);
		int degreeNumber = degree.getDegreeNumber();

		DialogueTree tree = degreeNumber < MIN_DEGREE
				? SanguineMonolithDialogueTrees.unworthy()
				: SanguineMonolithDialogueTrees.hub(serverPlayer, degreeNumber,
						!(worldIn.getBlockEntity(pos) instanceof SanguineMonolithBlockEntity whole) || whole.mayShatter(serverPlayer));

		MonolithDialogueContext.open(serverPlayer, pos, tree);
		PacketHandler.sendToPlayer(serverPlayer, new OpenDialoguePacket(tree));

		return InteractionResult.SUCCESS;
	}

	public static boolean pressFurther(ServerPlayer player) {
		if (!ProgressionGates.hasDegree(player, 7)) return false;
		SanguineMonolithBlockEntity monolith = MonolithDialogueContext.takeBlock(player,
				SanguineMonolithDialogueTrees.EVENT_SHATTER);
		if (monolith == null) return false;
		if (monolith.isBreaking() || monolith.isBroken()) {
			player.displayClientMessage(Component.translatable("hemomancy.monolith.already_breaking"), true);
			return false;
		}
		if (!monolith.mayShatter(player)) {
			player.displayClientMessage(Component.translatable("hemomancy.monolith.not_its_builder"), true);
			return false;
		}
		monolith.incrementArchonInteractions();
		monolith.beginBreak(player);
		return true;
	}

	/** The sound and black shards of the split, for the block entity when the halves fall. */
	public static void shatterBurst(ServerLevel level, BlockPos pos) {
		explodeIntoBlackShards(level, pos);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level worldIn, BlockPos pos, Player player,
			BlockHitResult result) {
		return handleInteraction(worldIn, pos, player);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level worldIn, BlockPos pos,
			Player player, InteractionHand handIn, BlockHitResult result) {
		// A cracked or broken stone lets a held item go on to its own use, so Blood Projection can be started on the
		// husk itself; only an empty hand reaches the hint. A cell hand is a cast, not a thing to ask the stone about,
		// so it goes on to its own use on a whole stone too, where any other item opens the stone's hub.
		if (!stack.isEmpty() && (stack.getItem() instanceof com.vincenthuto.hemomancy.common.item.harbinger.tool.living.ICellHand
				|| worldIn.getBlockEntity(pos) instanceof SanguineMonolithBlockEntity stone && (stone.isBreaking() || stone.isBroken()))) {
			return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
		}
		handleInteraction(worldIn, pos, player);
		return ItemInteractionResult.SUCCESS;
	}

	private static void explodeIntoBlackShards(Level level, BlockPos pos) {
		level.playSound(null, pos, SoundInit.BLOCK_SANGUINE_MONOLITH_SHATTER.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
		if (!level.isClientSide) {
			PacketHandler.sendMonolithShatterBurst(
					new net.minecraft.world.phys.Vec3(pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5),
					SHATTER_PACKET_RADIUS,
					(ServerLevel) level);
		}
	}
}

package com.vincenthuto.hemomancy.common.entity.utility;

import com.vincenthuto.hemomancy.common.block.harbinger.functional.TransfusionChairBlock;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionChairBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The invisible seat a Transfusion Chair's sitter rides, awake, as the Covenant Throne's seat is. It carries the
 * chair's position, whether a line is open and the donor's colour, for the client's pose and line. On the server, the
 * moment it loses its rider it tells the chair, so standing up, dying, leaving or being moved ends a sitting at once;
 * it discards itself when its chair is gone or nobody rides it.
 */
public final class TransfusionSeatEntity extends Entity {
	private static final EntityDataAccessor<BlockPos> CHAIR = SynchedEntityData.defineId(TransfusionSeatEntity.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<Boolean> DRIPPING = SynchedEntityData.defineId(TransfusionSeatEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(TransfusionSeatEntity.class, EntityDataSerializers.INT);
	private static final String TAG_CHAIR = "Chair";
	/** How far a sitter may look aside from the chair's facing, in degrees. */
	private static final float HEAD_TURN = 100.0F;

	public TransfusionSeatEntity(EntityType<?> type, Level level) {
		super(type, level);
		this.noPhysics = true;
		this.setInvisible(true);
	}

	public TransfusionSeatEntity(Level level, BlockPos chair, double x, double y, double z) {
		this(EntityInit.transfusion_seat.get(), level);
		this.entityData.set(CHAIR, chair.immutable());
		this.setPos(x, y, z);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(CHAIR, BlockPos.ZERO);
		builder.define(DRIPPING, false);
		builder.define(COLOR, 0);
	}

	public BlockPos chairPos() {
		return entityData.get(CHAIR);
	}

	/** Whether a line runs from the stand to the sitter's arm. */
	public boolean dripping() {
		return entityData.get(DRIPPING);
	}

	/** The donor's colour while a line runs (0xRRGGBB). */
	public int color() {
		return entityData.get(COLOR);
	}

	public void setDrip(boolean dripping, int color) {
		entityData.set(DRIPPING, dripping);
		entityData.set(COLOR, color);
	}

	public boolean isForChair(BlockPos pos) {
		return chairPos().equals(pos);
	}

	@Override
	public void tick() {
		super.tick();
		this.noPhysics = true;
		this.setDeltaMovement(0.0D, 0.0D, 0.0D);
		if (level().isClientSide) return;
		if (!level().getBlockState(chairPos()).is(BlockInit.transfusion_chair.get()) || getPassengers().isEmpty()) {
			discard();
		}
	}

	/** The sitter's body stays square to the chair, so their right arm lies on the arm board; the head turns freely. */
	@Override
	protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
		super.positionRider(passenger, callback);
		keepSquare(passenger);
	}

	@Override
	public void onPassengerTurned(Entity passenger) {
		keepSquare(passenger);
	}

	private void keepSquare(Entity passenger) {
		BlockState chair = level().getBlockState(chairPos());
		if (!chair.is(BlockInit.transfusion_chair.get())) return;
		float yaw = chair.getValue(TransfusionChairBlock.FACING).toYRot();
		passenger.setYBodyRot(yaw);
		float turned = Mth.wrapDegrees(passenger.getYRot() - yaw);
		float held = Mth.clamp(turned, -HEAD_TURN, HEAD_TURN);
		passenger.yRotO += held - turned;
		passenger.setYRot(passenger.getYRot() + held - turned);
		passenger.setYHeadRot(passenger.getYRot());
	}

	/** On the server, a seat that loses its rider tells its chair the same tick. */
	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (!level().isClientSide && level().getBlockEntity(chairPos()) instanceof TransfusionChairBlockEntity chair) {
			chair.vacate();
		}
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		NbtUtils.readBlockPos(tag, TAG_CHAIR).ifPresent(pos -> entityData.set(CHAIR, pos));
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.put(TAG_CHAIR, NbtUtils.writeBlockPos(chairPos()));
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}
}

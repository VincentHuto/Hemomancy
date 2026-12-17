package com.vincenthuto.hemomancy.common.entity.mob.animal;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowLedger;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodVialItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class SamplingMountEntity extends PathfinderMob {
    public static final int FORWARD = 1, BACK = 2, LEFT = 4, RIGHT = 8, JUMP = 16, DIVE = 32, LATCH = 64;
    private static final EntityDataAccessor<Boolean> SADDLED = SynchedEntityData.defineId(SamplingMountEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ANCHORED = SynchedEntityData.defineId(SamplingMountEntity.class, EntityDataSerializers.BOOLEAN);
    private static final BloodAccounting.Source FEED = BloodAccounting.Source.of("flea_leap_feed", Category.TOOL, false);
    private static final double POUCH_CAPACITY = 150;
    private static final double LEAP_COST = 25;
    private static final com.vincenthuto.hemomancy.common.entity.SyncedOwner OWNER =
            com.vincenthuto.hemomancy.common.entity.SyncedOwner.define(SamplingMountEntity.class);

    private boolean mayUse(Player player) {
        return OWNER.get(this) != null
                && com.vincenthuto.hemomancy.common.tile.BloodDrawRights.isKeeperOrKin(player, OWNER.get(this));
    }
    private final NonNullList<ItemStack> vials = NonNullList.withSize(4, ItemStack.EMPTY);
    private double pouch;
    private double jumpBlood;
    private int input;
    private int charge;
    private long inputUntil;
    private boolean latchPressed;
    private BlockPos anchor;

    public SamplingMountEntity(EntityType<? extends SamplingMountEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder mountAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.30);
    }

    public static AttributeSupplier.Builder fleaAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.27);
    }

    public boolean leech() { return getType() == EntityInit.riding_leech.get(); }
    public boolean wildFlea() { return getType() == EntityInit.flea.get(); }
    public boolean saddled() { return entityData.get(SADDLED); }
    public boolean anchored() { return entityData.get(ANCHORED); }

    public void claim(UUID keeper) {
        OWNER.set(this, keeper);
        setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(3, new RandomStrollGoal(this, 0.6));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        OWNER.defineDefault(builder);
        builder.define(SADDLED, false);
        builder.define(ANCHORED, false);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return saddled() && getFirstPassenger() instanceof Player rider ? rider : null;
    }

    @Override
    public boolean isControlledByLocalInstance() {
        return isVehicle() ? !level().isClientSide : super.isControlledByLocalInstance();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0, leech() ? 0.66 : 1.04, 0);
    }

    @Override
    protected int decreaseAirSupply(int air) {
        return leech() ? air : super.decreaseAirSupply(air);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (wildFlea() || OWNER.get(this) == null) return super.mobInteract(player, hand);
        ItemStack item = player.getItemInHand(hand);
        boolean equipping = item.is(ItemInit.sampling_saddle.get()) && !saddled();
        if (!equipping && (!saddled() || (!item.isEmpty() && !(item.getItem() instanceof BloodVialItem)))) {
            return super.mobInteract(player, hand);
        }
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (!mayUse(player)) return InteractionResult.PASS;
        if (equipping) {
            var data = item.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                    net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
            pouch = Math.clamp(data.getDouble("SamplingPouch"), 0, POUCH_CAPACITY);
            item.shrink(1);
            entityData.set(SADDLED, true);
            return InteractionResult.CONSUME;
        }
        if (!saddled() || !(player instanceof ServerPlayer keeper)) return InteractionResult.PASS;
        if (item.getItem() instanceof BloodVialItem) {
            for (int i = 0; i < vials.size(); i++) {
                ItemStack current = vials.get(i);
                if (current.isEmpty()) {
                    vials.set(i, item.copyWithCount(1));
                    item.shrink(1);
                    report(keeper);
                    return InteractionResult.CONSUME;
                }
            }
            return InteractionResult.CONSUME;
        }
        if (item.isEmpty() && player.isShiftKeyDown()) {
            for (int i = 0; i < vials.size(); i++) {
                if (!vials.get(i).isEmpty()) {
                    ItemStack removed = vials.set(i, ItemStack.EMPTY);
                    if (!keeper.addItem(removed)) keeper.drop(removed, false);
                    return InteractionResult.CONSUME;
                }
            }
            if (pouch > 0) {
                pouch -= BloodFlowLedger.applyDirectIncome(keeper, HemoCapabilityAccess.getBloodVolume(keeper),
                        "sampling_saddle_draw", "blood_source.hemomancy.sampling_saddle_draw", Category.TOOL, pouch, 1);
            } else if (!isVehicle()) {
                entityData.set(SADDLED, false);
                if (!keeper.addItem(new ItemStack(ItemInit.sampling_saddle.get()))) spawnAtLocation(ItemInit.sampling_saddle.get());
            }
            report(keeper);
            return InteractionResult.CONSUME;
        }
        if (item.isEmpty() && !isVehicle() && player.startRiding(this)) {
            report(keeper);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    public double project(ServerPlayer player, double rate) {
        if (leech() || wildFlea() || !mayUse(player)) return 0;
        double paid = BloodAccounting.payUpkeep(player, Math.min(rate, 4 * LEAP_COST - jumpBlood), FEED, 1, false).paid();
        jumpBlood += paid;
        return paid;
    }

    public void stashOverflow(ServerPlayer rider, double amount) {
        if (getControllingPassenger() == rider && mayUse(rider) && amount > 0) {
            pouch = Math.min(POUCH_CAPACITY, pouch + amount);
        }
    }

    private void report(ServerPlayer player) {
        long count = vials.stream().filter(stack -> !stack.isEmpty()).count();
        player.displayClientMessage(Component.translatable("message.hemomancy.sampling_mount.readout",
                count, Math.round(pouch), (int) (jumpBlood / LEAP_COST)), true);
    }

    public void steer(ServerPlayer rider, int flags) {
        if (getControllingPassenger() != rider || !rider.isAlive() || rider.isSpectator()
                || !mayUse(rider) || (flags & ~127) != 0) return;
        input = flags;
        inputUntil = level().getGameTime() + 12;
    }

    @Override
    public void travel(Vec3 inputVector) {
        if (!(getControllingPassenger() instanceof Player rider)) {
            clearAnchor();
            charge = 0;
            input = 0;
            super.travel(inputVector);
            return;
        }
        if (level().isClientSide) return;
        int flags = level().getGameTime() <= inputUntil ? input : 0;
        float forward = ((flags & FORWARD) != 0 ? 1 : 0) - ((flags & BACK) != 0 ? 1 : 0);
        float strafe = ((flags & LEFT) != 0 ? 1 : 0) - ((flags & RIGHT) != 0 ? 1 : 0);
        if (!anchored()) face(rider.getYRot());
        Vec3 movement = new Vec3(strafe, 0, forward);
        if (leech() && isInWater()) {
            swim(rider, flags, movement);
        } else {
            clearAnchor();
            if (!leech()) leap(flags, movement);
            setSpeed(leech() ? 0.11F : 0.39F);
            super.travel(movement);
        }
    }

    private void leap(int flags, Vec3 movement) {
        if ((flags & JUMP) != 0) {
            if (onGround()) charge = Math.min(20, charge + 1);
        } else if (charge > 0) {
            if (onGround()) {
                boolean charged = charge >= 6 && jumpBlood >= LEAP_COST;
                if (charged) jumpBlood -= LEAP_COST;
                Vec3 direction = movement.horizontalDistanceSqr() > 0 ? movement.normalize() : new Vec3(0, 0, 1);
                direction = direction.yRot(-getYRot() * ((float) Math.PI / 180F));
                double speed = charged ? 0.55 + charge * 0.026 : 0.2;
                setDeltaMovement(direction.x * speed, charged ? 0.8 + charge * 0.019 : 0.42, direction.z * speed);
                hasImpulse = true;
            }
            charge = 0;
        }
    }

    private void swim(Player rider, int flags, Vec3 movement) {
        boolean pressed = (flags & LATCH) != 0;
        if (pressed && !latchPressed) {
            if (anchor != null) clearAnchor();
            else {
                Vec3 start = getEyePosition();
                BlockHitResult hit = level().clip(new ClipContext(start, start.add(rider.getLookAngle().scale(2.5)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                if (hit.getType() == HitResult.Type.BLOCK) {
                    anchor = hit.getBlockPos();
                    var face = hit.getDirection();
                    if (face.getAxis().isHorizontal()) face(face.toYRot());
                    entityData.set(ANCHORED, true);
                }
            }
        }
        latchPressed = pressed;
        if (anchor != null && (!level().isLoaded(anchor) || level().getBlockState(anchor).getCollisionShape(level(), anchor).isEmpty())) {
            clearAnchor();
        }
        if (anchor != null) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        double vertical = ((flags & JUMP) != 0 ? 0.20 : 0) - ((flags & DIVE) != 0 ? 0.20 : 0);
        Vec3 horizontal = movement.normalize().yRot(-getYRot() * ((float) Math.PI / 180F)).scale(0.31);
        Vec3 desired = horizontal.add(0, vertical, 0);
        setDeltaMovement(getDeltaMovement().lerp(desired, 0.38));
        move(MoverType.SELF, getDeltaMovement());
    }

    private void face(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
    }

    private void clearAnchor() {
        anchor = null;
        latchPressed = false;
        if (!level().isClientSide) entityData.set(ANCHORED, false);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (saddled()) {
            entityData.set(SADDLED, false);
            ItemStack saddle = new ItemStack(ItemInit.sampling_saddle.get());
            if (pouch > 0) {
                CompoundTag data = new CompoundTag();
                data.putDouble("SamplingPouch", pouch);
                saddle.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                        net.minecraft.world.item.component.CustomData.of(data));
                pouch = 0;
            }
            spawnAtLocation(saddle);
        }
        for (int i = 0; i < vials.size(); i++) {
            ItemStack stack = vials.set(i, ItemStack.EMPTY);
            if (!stack.isEmpty()) spawnAtLocation(stack);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        OWNER.save(this, tag);
        ContainerHelper.saveAllItems(tag, vials, registryAccess());
        tag.putBoolean("SamplingSaddle", saddled());
        tag.putDouble("Pouch", pouch);
        tag.putDouble("LeapBlood", jumpBlood);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        OWNER.load(this, tag);
        ContainerHelper.loadAllItems(tag, vials, registryAccess());
        entityData.set(SADDLED, tag.getBoolean("SamplingSaddle"));
        pouch = Math.clamp(tag.getDouble("Pouch"), 0, POUCH_CAPACITY);
        jumpBlood = Math.clamp(tag.getDouble("LeapBlood"), 0, 4 * LEAP_COST);
    }
}

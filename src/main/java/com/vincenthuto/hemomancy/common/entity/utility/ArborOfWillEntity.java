package com.vincenthuto.hemomancy.common.entity.utility;

import com.vincenthuto.hemomancy.common.entity.utility.arbor.ArborOfWillVisualRules;
import com.vincenthuto.hemomancy.common.entity.SyncedOwner;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hemomancy.common.encounter.ChamberVisitService;
import com.vincenthuto.hemomancy.common.encounter.carve.MindSpikePlanting;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.OpenArborSkillsPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/** Owner-bound, non-authoritative presentation anchor for the Chamber's Arbor of Will. */
public final class ArborOfWillEntity extends Entity {
    private static final SyncedOwner OWNER = SyncedOwner.define(ArborOfWillEntity.class);
    private static final EntityDataAccessor<Integer> DEGREE =
            SynchedEntityData.defineId(ArborOfWillEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> POMES =
            SynchedEntityData.defineId(ArborOfWillEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHAMBER_RADIUS =
            SynchedEntityData.defineId(ArborOfWillEntity.class, EntityDataSerializers.INT);
    /** The owner's Mind Spike is lodged in the trunk: their sky is cracked. */
    private static final EntityDataAccessor<Boolean> SPIKED =
            SynchedEntityData.defineId(ArborOfWillEntity.class, EntityDataSerializers.BOOLEAN);
    /** How high above the Arbor's base the Spike is lodged, on the gate's side (+z); the renderer draws it there. */
    public static final double SPIKE_HEIGHT = 1.35D;
    /** How far above or below the Spike a sneaking use still counts as on it. */
    private static final double SPIKE_REACH = 0.75D;

    public ArborOfWillEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        OWNER.defineDefault(builder);
        builder.define(DEGREE, 0);
        builder.define(POMES, 0);
        builder.define(CHAMBER_RADIUS, 4);
        builder.define(SPIKED, false);
    }

    public void configure(ServerPlayer owner, int chamberRadius, int pomes) {
        OWNER.set(this, owner.getUUID());
        entityData.set(DEGREE, ArborOfWillVisualRules.visualDegree(HemoCapabilityAccess.getPlayerDegreeNumber(owner),
                HemoCapabilityAccess.getInitiatoryDegree(owner).getArchonPath()));
        entityData.set(POMES, Math.max(0, Math.min(9, pomes)));
        entityData.set(CHAMBER_RADIUS, Math.max(3, chamberRadius));
    }

    /** A client-side stand-in drawn through a husk's eye: the room's arbor as the snapshot describes it. */
    public void configureStandIn(int visualDegree, int pomes, int chamberRadius) {
        entityData.set(DEGREE, visualDegree);
        entityData.set(POMES, Math.max(0, Math.min(9, pomes)));
        entityData.set(CHAMBER_RADIUS, Math.max(3, chamberRadius));
    }

    public Optional<UUID> ownerId() { return Optional.ofNullable(OWNER.get(this)); }
    public boolean isOwnedBy(Player player) { return ownerId().filter(player.getUUID()::equals).isPresent(); }
    public int degree() { return entityData.get(DEGREE); }
    public int pomesConsumed() { return entityData.get(POMES); }
    public int chamberRadius() { return entityData.get(CHAMBER_RADIUS); }
    public boolean spiked() { return entityData.get(SPIKED); }
    public void setSpiked(boolean spiked) { entityData.set(SPIKED, spiked); }

    @Override public void tick() { super.tick(); setDeltaMovement(0, 0, 0); }
    @Override public boolean isPickable() { return true; }
    @Override public boolean isInvulnerable() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public void push(Entity entity) { }
    @Override public void push(double x, double y, double z) { }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        // The Spike answers in either hand and from anyone: a visitor in another's room is told it is not theirs.
        if (player.getItemInHand(hand).is(ItemInit.mind_spike.get())) {
            if (player instanceof ServerPlayer serverPlayer) {
                Optional<Component> refusal = MindSpikePlanting.refusal(serverPlayer);
                if (refusal.isPresent()) {
                    serverPlayer.displayClientMessage(refusal.get(), true);
                    return InteractionResult.FAIL;
                }
                return MindSpikePlanting.start(serverPlayer, this, hand) ? InteractionResult.CONSUME : InteractionResult.FAIL;
            }
            return InteractionResult.SUCCESS;
        }
        if (hand != InteractionHand.MAIN_HAND || !isOwnedBy(player)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            PacketHandler.sendToPlayer(serverPlayer, new OpenArborSkillsPacket(-1));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Sneak-use on the lodged Spike closes the owner's crack over from view, or opens it again. */
    @Override
    public InteractionResult interactAt(Player player, Vec3 hit, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !spiked() || !player.isSecondaryUseActive() || !isOwnedBy(player)
                || player.getItemInHand(hand).is(ItemInit.mind_spike.get())
                || hit.z < 0.0D || Math.abs(hit.y - SPIKE_HEIGHT) > SPIKE_REACH) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (ChamberVisitService.isObservational(serverPlayer)) return InteractionResult.PASS;
            ChamberOfWillManager manager = ChamberOfWillManager.get(serverPlayer.getServer());
            boolean hidden = manager.toggleCrackHidden(serverPlayer.getUUID());
            manager.syncTo(serverPlayer);
            serverPlayer.displayClientMessage(Component.translatable(hidden
                    ? "message.hemomancy.mind_spike.crack_hidden" : "message.hemomancy.mind_spike.crack_shown")
                    .withStyle(ChatFormatting.DARK_RED), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        OWNER.load(this, tag);
        entityData.set(DEGREE, tag.getInt("Degree"));
        entityData.set(POMES, tag.getInt("Pomes"));
        entityData.set(CHAMBER_RADIUS, Math.max(3, tag.getInt("ChamberRadius")));
        entityData.set(SPIKED, tag.getBoolean("Spiked"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        OWNER.save(this, tag);
        tag.putInt("Degree", degree());
        tag.putInt("Pomes", pomesConsumed());
        tag.putInt("ChamberRadius", chamberRadius());
        tag.putBoolean("Spiked", spiked());
    }
}

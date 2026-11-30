package com.vincenthuto.hemomancy.common.capability.player.harbinger.equipment;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.IScars;
import com.vincenthuto.hemomancy.common.damage.DamageStages;
import com.vincenthuto.hemomancy.common.event.LastRiteHelper;
import com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu;
import com.vincenthuto.hemomancy.common.init.AttributeInit;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.BloodGourdItem;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketCurvedHornAnimation;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketGourdScarSync;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.SyncEquipmentLayerVisibilityPacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.scars.PacketEquipmentSync;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import com.vincenthuto.hemomancy.common.util.AttributeModifiers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Collection;
import java.util.Collections;

@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public class HarbingerEquipmentEntityEventHandler {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGlideTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.hasEffect(EffectInit.noctifly_agaric)) return;

        // This runs AFTER vanilla updateFallFlying (which cancels fall-flying when no
        // elytra is equipped). Re-enable elytra gliding every tick while the player is
        // airborne and not using the creative-hover mode.
        boolean airborne = !player.onGround() && !player.isInWater() && !player.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
        boolean creativeHovering = player.getAbilities().flying;

        if (airborne && !creativeHovering) {
            double vertY = player.getDeltaMovement().y;
            boolean alreadyGliding = player.isFallFlying();
            // Maintain when already gliding, or initiate only when falling fast enough
            // (threshold avoids triggering on normal jumps or 1-block step-downs).
            boolean initiateGlide = vertY < -0.3;
            if (alreadyGliding || initiateGlide) {
                player.startFallFlying();
            }
        }
    }

    /** The Horn in the charm slot is a Last Rite: it arms only while nothing else is armed. */
    public static void syncCurvedHornRite(Player player) {
        if (player.level().isClientSide()) return;
        if (HemoCapabilityAccess.getEquipment(player).getStackInSlot(HarbingerEquipmentMenu.CHARM_SLOT_INDEX).is(ItemInit.curved_horn.get())) {
            if (!LastRiteHelper.hasArmedSource(player)) LastRiteHelper.arm(player, LastRiteHelper.CURVED_HORN_ID);
        } else {
            LastRiteHelper.clearIfArmed(player, LastRiteHelper.CURVED_HORN_ID);
        }
    }

    /**
     * A Last Rite of the death-save stage in {@link DamageStages}: when the Horn is the armed rite and the shared
     * cooldown is over, a lethal hit is cut to leave the player at 1 health, for 1 durability.
     */
    public static boolean tryCurvedHornSave(ServerPlayer player, LivingDamageEvent.Pre event) {
        ItemStack horn = HemoCapabilityAccess.getEquipment(player).getStackInSlot(HarbingerEquipmentMenu.CHARM_SLOT_INDEX);
        if (!horn.is(ItemInit.curved_horn.get()) || !DamageStages.isLethal(player, event)
                || !LastRiteHelper.canFire(player, LastRiteHelper.CURVED_HORN_ID)) {
            return false;
        }
        LastRiteHelper.consume(player, LastRiteHelper.CURVED_HORN_ID);
        horn.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        player.addEffect(new MobEffectInstance(EffectInit.blood_rush, 200, 1));
        DamageStages.leaveBarelyAlive(player, event);
        ServerLevel world = player.serverLevel();
        world.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.AMBIENT, 0.5f, 0.5f);
        PacketHandler.sendToPlayer(player, new PacketCurvedHornAnimation());
        return true;
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Entity target = event.getTarget();
        if (target instanceof ServerPlayer) {
            syncSlots((ServerPlayer) target, Collections.singletonList(event.getEntity()));
        }
        if (event.getEntity() instanceof ServerPlayer tracker && target instanceof ServerPlayer trackedPlayer) {
            syncLayerVisibilityToPlayer(trackedPlayer, tracker);
        }
    }
    // --- Network sync ---

    public static void syncSlot(Player player, byte slot, ItemStack stack, Collection<? extends Player> receivers) {

        if (stack.getItem() instanceof BloodGourdItem) {
            IBloodVolume bloodVolume = HemoCapabilityAccess.getBloodVolume(stack).orElse(null);
            PacketGourdScarSync pkt = new PacketGourdScarSync(player.getId(), slot, stack, bloodVolume != null ? bloodVolume.getBloodVolume() : 0);
            for (Player receiver : receivers) {
                PacketHandler.sendToPlayer((ServerPlayer) receiver, pkt);
            }
        } else {
            PacketEquipmentSync pkt = new PacketEquipmentSync(player.getId(), slot, stack);
            for (Player receiver : receivers) {
                PacketHandler.sendToPlayer((ServerPlayer) receiver, pkt);
            }
        }

    }

    public static void syncSlots(Player player, Collection<? extends Player> receivers) {
        var equipment = HemoCapabilityAccess.getEquipment(player);
        for (byte i = 0; i < equipment.getSlots(); i++) {
            syncSlot(player, i, equipment.getStackInSlot(i), receivers);
        }
    }

    public static void syncLayerVisibilityToClient(ServerPlayer player) {
        var equipment = HemoCapabilityAccess.getEquipment(player);
        PacketHandler.sendToPlayerAndTrackers(player,
                new SyncEquipmentLayerVisibilityPacket(player.getId(),
                        equipment.isRenderLayerVisible(IScars.FUNGAL_SLOT),
                        equipment.isRenderLayerVisible(com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu.JAR_SLOT_INDEX),
                        equipment.isRenderLayerVisible(com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu.CHARM_SLOT_INDEX),
                        equipment.isRenderLayerVisible(com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu.GOURD_SLOT_INDEX),
                        equipment.isRenderLayerVisible(com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu.BANDOLIER_SLOT_INDEX)));
    }

    public static void syncLayerVisibilityToPlayer(ServerPlayer source, ServerPlayer receiver) {
        var equipment = HemoCapabilityAccess.getEquipment(source);
        PacketHandler.sendToPlayer(receiver,
                new SyncEquipmentLayerVisibilityPacket(source.getId(),
                        equipment.isRenderLayerVisible(IScars.FUNGAL_SLOT),
                        equipment.isRenderLayerVisible(com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu.JAR_SLOT_INDEX),
                        equipment.isRenderLayerVisible(com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu.CHARM_SLOT_INDEX),
                        equipment.isRenderLayerVisible(com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu.GOURD_SLOT_INDEX),
                        equipment.isRenderLayerVisible(com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu.BANDOLIER_SLOT_INDEX)));
    }

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        // tick equipment item handler (non-scar equipment)
        HemoCapabilityAccess.getEquipment(player).tick();
        syncCurvedHornRite(player);
        // Fungal Elytra needs the modifier too so canFallFly() returns ALLOW (onGlideTick does the gliding)
        AttributeModifiers.sync(player.getAttribute(AttributeInit.getFlightAttribute()), AttributeInit.getElytraModifier(),
                player.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(player) || player.hasEffect(EffectInit.noctifly_agaric));
    }
}

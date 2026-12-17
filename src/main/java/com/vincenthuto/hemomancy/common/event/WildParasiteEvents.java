package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.entity.menagerie.WildParasite;
import com.vincenthuto.hemomancy.common.entity.menagerie.WildParasiteRules;
import com.vincenthuto.hemomancy.common.entity.menagerie.WildParasiteState;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tile.functional.SpecimenJarData;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.menagerie.WildParasiteVisualPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Arrays;

@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class WildParasiteEvents {
    private WildParasiteEvents() {}

    @SubscribeEvent
    public static void onHostTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob host) || !(host.level() instanceof ServerLevel level)
                || !host.isAlive() || host.isBaby() || Math.floorMod(host.tickCount + host.getId(), 20) != 0) return;
        WildParasiteState state = HemoCapabilityAccess.wildParasites(host);
        if (state.parasite() != null || state.domestic() || HemoCapabilityAccess.isCultivated(host)
                || host instanceof OwnableEntity owned && owned.getOwnerUUID() != null) return;
        long now = level.getGameTime();
        if (now < state.nextRoll()) return;
        var eligible = Arrays.stream(WildParasite.values()).filter(kind -> kind.acceptsHost(host.getType()))
                .filter(kind -> kind != WildParasite.MOSQUITO || level.getBiome(host.blockPosition()).is(WildParasite.MOSQUITO_HABITAT))
                .toList();
        if (eligible.isEmpty()) return;
        WildParasite found = WildParasiteRules.pick(eligible, state.nextRoll() == -1, host.getRandom().nextDouble(),
                host.getRandom().nextInt(eligible.size()));
        WildParasiteState next = new WildParasiteState(found, WildParasiteRules.nextRoll(now, false), false);
        HemoCapabilityAccess.setWildParasites(host, next);
        if (found != null) PacketHandler.sendToTrackers(host, packet(host, next));
    }

    @SubscribeEvent
    public static void onBirth(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() != null && event.getChild() != null) {
            HemoCapabilityAccess.setWildParasites(event.getChild(), new WildParasiteState("", -1, true));
        }
    }

    @SubscribeEvent
    public static void onTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof LivingEntity host && event.getEntity() instanceof ServerPlayer viewer) {
            var state = HemoCapabilityAccess.wildParasites(host);
            if (state.parasite() != null) PacketHandler.sendToPlayer(viewer, packet(host, state));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getTarget() instanceof LivingEntity host) collect(event, host);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof LivingEntity host) collect(event, host);
    }

    private static void collect(PlayerInteractEvent event, LivingEntity host) {
        ItemStack stack = event.getItemStack();
        if (!isJar(stack) || SpecimenJarData.hasContents(stack) || !host.isAlive() || event.getEntity().isSpectator()) return;
        var state = HemoCapabilityAccess.wildParasites(host);
        // An interact-at packet is followed by a general interact packet on some clients.
        // Keep the same click from taking the host after it took the parasite.
        long now = host.level().getGameTime();
        if (state.parasite() == null && state.nextRoll() != WildParasiteRules.nextRoll(now, true)) return;
        if (event instanceof PlayerInteractEvent.EntityInteractSpecific hit) {
            hit.setCancellationResult(InteractionResult.SUCCESS);
            hit.setCanceled(true);
        } else if (event instanceof PlayerInteractEvent.EntityInteract hit) {
            hit.setCancellationResult(InteractionResult.SUCCESS);
            hit.setCanceled(true);
        }
        if (state.parasite() != null && event.getEntity() instanceof ServerPlayer player) {
            capture(player, host, event.getHand());
        }
    }

    public static boolean capture(ServerPlayer player, LivingEntity host, InteractionHand hand) {
        ItemStack empty = player.getItemInHand(hand);
        if (!host.isAlive() || host.level() != player.level() || player.isSpectator()
                || !isJar(empty) || SpecimenJarData.hasContents(empty)) return false;
        var state = HemoCapabilityAccess.wildParasites(host);
        WildParasite kind = state.parasite();
        if (kind == null) return false;
        if (host instanceof OwnableEntity owned && owned.getOwnerUUID() != null
                && !owned.getOwnerUUID().equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.hemomancy.parasite.pet"), true);
            return false;
        }
        ItemStack filled = new ItemStack(BlockInit.specimen_jar.get());
        SpecimenJarData.setParasite(filled, kind);
        if (!player.getAbilities().instabuild) {
            empty.shrink(1);
            if (empty.isEmpty()) player.setItemInHand(hand, filled);
            else if (!player.addItem(filled)) player.drop(filled, false);
        } else if (!player.addItem(filled)) {
            player.drop(filled, false);
        }
        var cleared = new WildParasiteState("", WildParasiteRules.nextRoll(host.level().getGameTime(), true), state.domestic());
        HemoCapabilityAccess.setWildParasites(host, cleared);
        PacketHandler.sendToTrackers(host, packet(host, cleared));
        player.displayClientMessage(Component.translatable("message.hemomancy.parasite.caught", kind.displayName()), true);
        return true;
    }

    private static boolean isJar(ItemStack stack) {
        return stack.is(BlockInit.specimen_jar.get().asItem());
    }

    private static WildParasiteVisualPacket packet(LivingEntity host, WildParasiteState state) {
        return new WildParasiteVisualPacket(host.getId(), host.getUUID(), state.kind());
    }
}

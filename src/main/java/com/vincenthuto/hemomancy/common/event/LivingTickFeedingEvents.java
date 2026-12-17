package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class LivingTickFeedingEvents {
    private LivingTickFeedingEvents() {}

    @SubscribeEvent
    public static void feedHost(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || !(event.getTarget() instanceof Animal animal)
                || !animal.isFood(event.getItemStack())) return;
        float recovery = Math.min(2F, HemoCapabilityAccess.tickFeedingDamage(animal));
        if (recovery <= 0 || animal.getHealth() >= animal.getMaxHealth()) return;
        float before = animal.getHealth();
        animal.heal(recovery);
        float healed = animal.getHealth() - before;
        if (healed <= 0) return;
        HemoCapabilityAccess.addTickFeedingDamage(animal, -healed);
        if (!event.getEntity().getAbilities().instabuild) event.getItemStack().shrink(1);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}

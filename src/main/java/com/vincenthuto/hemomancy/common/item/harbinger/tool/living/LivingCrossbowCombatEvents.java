package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.projectile.BloodBoltEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * A Living Crossbow bolt that lands starts its chain. The Disrupted the struck body carried is read before the bolt's
 * hit lays its own level, so only a body that was already charged conducts the chain's finisher.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class LivingCrossbowCombatEvents {
    /** Keyed by the hit's source, which lives only as long as the hit: nothing outlives the damage event. */
    private static final Map<DamageSource, Map<UUID, Integer>> PRIOR_DISRUPTED = new WeakHashMap<>();

    private LivingCrossbowCombatEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void readCharge(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide
                || !(event.getSource().getDirectEntity() instanceof BloodBoltEntity)) return;
        PRIOR_DISRUPTED.computeIfAbsent(event.getSource(), ignored -> new HashMap<>())
                .put(event.getEntity().getUUID(), SchoolStates.levels(event.getEntity(), SchoolState.DISRUPTED));
    }

    @SubscribeEvent
    public static void successfulImpact(LivingDamageEvent.Post event) {
        if (!(event.getSource().getDirectEntity() instanceof BloodBoltEntity bolt)) return;
        Map<UUID, Integer> byTarget = PRIOR_DISRUPTED.get(event.getSource());
        Integer prior = byTarget == null ? null : byTarget.remove(event.getEntity().getUUID());
        if (SchoolDamage.hasHealthOrAbsorptionDamage(event)) {
            bolt.chainFrom(event.getEntity(), event.getOriginalDamage(), prior == null ? 0 : prior);
        }
    }
}

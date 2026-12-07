package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodSpills;
import com.vincenthuto.hemomancy.common.world.ground.pool.SpillRules;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Where blood leaves bodies for the ground (ground blood, stage 1): a blow that landed, a death that stood (last, so a
 * Last Rite or totem that cancels it spills nothing), and a hard bleed checked every
 * {@link SpillRules#BLEED_CHECK_TICKS}. {@link BloodSpills} decides whether anything spills.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class BloodSpillEvents {
	private BloodSpillEvents() {
	}

	@SubscribeEvent
	public static void onDamaged(LivingDamageEvent.Post event) {
		BloodSpills.hit(event.getEntity(), event.getSource(), event.getNewDamage());
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onDeath(LivingDeathEvent event) {
		BloodSpills.killed(event.getEntity(), event.getSource());
	}

	@SubscribeEvent
	public static void onEntityTick(EntityTickEvent.Post event) {
		if (event.getEntity() instanceof LivingEntity body && !body.level().isClientSide()
				&& body.tickCount % SpillRules.BLEED_CHECK_TICKS == 0) {
			BloodSpills.bleeds(body);
		}
	}
}

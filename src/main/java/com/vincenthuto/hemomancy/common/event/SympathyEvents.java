package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Drives the waking engine (ground blood, stage 2): each Harbinger's pools are visited every
 * {@link SympathyRules#ROLL_TICKS}, staggered by entity id, and every blow that lands puts its two bodies in one another's
 * fight. {@link SympathyService} decides everything.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class SympathyEvents {
	private SympathyEvents() {
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		if ((player.level().getGameTime() + player.getId()) % SympathyRules.ROLL_TICKS != 0L) return;
		SympathyService.visit(player, player.serverLevel().getRandom());
	}

	@SubscribeEvent
	public static void onDamaged(LivingDamageEvent.Post event) {
		LivingEntity victim = event.getEntity();
		if (victim.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
		// A summon or Drudge fights for its master: the blow puts the master in the fight too.
		SympathyService.traded(victim, attacker);
		LivingEntity master = ManipulationCombatHelper.controller(attacker);
		if (master != attacker) SympathyService.traded(victim, master);
	}
}

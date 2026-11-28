package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Dead Pledge's own clock (blood moveset, stage 3): each server tick its window, its instalments and its readout; a
 * login takes back what the last logout saved; death clears it. A change of dimension keeps it, so this is not a
 * {@code MovesetTicks} ticker. The logout's save runs from {@code TransientServerStateEvents} ({@link DeadPledgeTally#logout}).
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class DeadPledgeEvents {
	private DeadPledgeEvents() {
	}

	@SubscribeEvent
	public static void tick(PlayerTickEvent.Post event) {
		if (event.getEntity() instanceof ServerPlayer player) DeadPledgeTally.tick(player);
	}

	@SubscribeEvent
	public static void login(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) DeadPledgeTally.restore(player);
	}

	@SubscribeEvent
	public static void death(LivingDeathEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) DeadPledgeTally.clear(player);
	}
}

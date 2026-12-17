package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * A hit that lands hard ends a transfusion: a sitter whose drip is open and who takes
 * {@link TransfusionRules#INTERRUPT_DAMAGE} or more, or a hit that kills, is put out of the chair, which ends the drip
 * through the seat ({@code TransfusionChairBlockEntity#vacate}). What moved stays. A lighter hit is borne.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class TransfusionEvents {
	private TransfusionEvents() {
	}

	@SubscribeEvent
	public static void onDamaged(LivingDamageEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !TransfusionService.dripping(player)) return;
		if (event.getNewDamage() < TransfusionRules.INTERRUPT_DAMAGE && !player.isDeadOrDying()) return;
		player.stopRiding();
		TransfusionService.close(player);
		player.displayClientMessage(Component.translatable("message.hemomancy.transfusion.interrupted")
				.withStyle(ChatFormatting.GRAY), true);
	}
}

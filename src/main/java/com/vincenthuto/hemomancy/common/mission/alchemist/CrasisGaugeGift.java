package com.vincenthuto.hemomancy.common.mission.alchemist;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemper;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.mission.shared.OwedRewards;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * CQ-63 A: the Alchemist gives the Crasis Gauge once, with her D2 Temper lesson, against no further proof. It is
 * owed before the one-time flag is set, and {@link OwedRewards} hands it over. Owning it proves nothing; a lost one is
 * crafted.
 */
public final class CrasisGaugeGift {
	/** The lesson id whose telling gives it. */
	public static final String LESSON = "temper";

	private CrasisGaugeGift() {
	}

	/** Owes and delivers the Gauge unless it was given before. Returns whether this call gave it. */
	public static boolean give(ServerPlayer player) {
		BloodTemper temper = HemoCapabilityAccess.getBloodTemper(player);
		if (temper.gaugeGiven()) return false;
		OwedRewards.owe(player, List.of(new ItemStack(ItemInit.crasis_gauge.get())));
		temper.markGaugeGiven();
		player.displayClientMessage(Component.translatable("hemomancy.dialogue.event.alchemist_gauge_given")
				.withStyle(ChatFormatting.DARK_RED), false);
		OwedRewards.deliver(player);
		return true;
	}
}

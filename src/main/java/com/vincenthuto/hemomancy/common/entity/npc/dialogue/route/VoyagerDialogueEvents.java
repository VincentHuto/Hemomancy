package com.vincenthuto.hemomancy.common.entity.npc.dialogue.route;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.court.CourtDiscoveryProgress;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.HarbingerVoyagerEntity;
import com.vincenthuto.hemomancy.common.mission.voyager.LongDive;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.*;

/**
 * The Voyager's dialogue events: being observed, the Brined Court (explaining it, reading a Brine-Sealed Letter and
 * issuing the Relay Chart), and the Long Dive (taking it, and handing in a whale song).
 */
final class VoyagerDialogueEvents {
	private VoyagerDialogueEvents() {
	}

	/** Handles the event when it is one of this NPC's; false lets the next route try. */
	public static boolean handle(DialogueEvent event) {
		ServerPlayer player = event.getPlayer();
		switch (event.getEventId()) {
		case VoyagerIntroductionDialogue.OBSERVE -> event.setRewardDelivered(
				com.vincenthuto.hemomancy.common.mission.vicar.VoyagerIntroduction.observe(
						player, player.level().getEntity(event.getEntityId())));
		case CourtDiscoveryDialogue.VOYAGER_LEARN -> event.setRewardDelivered(
				court(player, event.getEntityId(), CourtDiscoveryProgress::recordVoyager));
		case CourtDiscoveryDialogue.VOYAGER_LETTER -> event.setRewardDelivered(
				court(player, event.getEntityId(), CourtDiscoveryProgress::recordLetter));
		case CourtDiscoveryDialogue.VOYAGER_CHART -> event.setRewardDelivered(court(player, event.getEntityId(), ignored -> false));
		case WhaleSongDialogue.VOYAGER_ACCEPT -> event.setRewardDelivered(
				LongDive.accept(player, player.level().getEntity(event.getEntityId())));
		case WhaleSongDialogue.VOYAGER_HAND_IN -> event.setRewardDelivered(
				LongDive.handIn(player, player.level().getEntity(event.getEntityId())) != LongDive.HandIn.REFUSED);
		default -> {
			return false;
		}
		}
		return true;
	}

	/** Every Court answer from a Voyager ends with the Relay Chart, when the player knows the Court and has none. */
	private static boolean court(ServerPlayer player, int entityId, Predicate<ServerPlayer> record) {
		// The purifying tree has no Court answers.
		if (!(player.level().getEntity(entityId) instanceof HarbingerVoyagerEntity)
				|| HemoCapabilityAccess.hasBegunPurification(player)) return false;
		boolean recorded = record.test(player);
		ItemStack chart = CourtDiscoveryProgress.takeChart(player);
		if (!chart.isEmpty()) {
			com.vincenthuto.hemomancy.common.mission.shared.OwedRewards.give(player, java.util.List.of(chart));
			player.displayClientMessage(Component.translatable("hemomancy.dialogue.event.relay_chart_issued")
					.withStyle(ChatFormatting.DARK_AQUA), false);
		} else if (CourtDiscoveryProgress.isKnown(player)) {
			player.displayClientMessage(Component.translatable("hemomancy.dialogue.event.relay_chart_carrying")
					.withStyle(ChatFormatting.GRAY), false);
		}
		return recorded || !chart.isEmpty();
	}
}

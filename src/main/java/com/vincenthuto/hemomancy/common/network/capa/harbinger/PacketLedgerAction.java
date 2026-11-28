package com.vincenthuto.hemomancy.common.network.capa.harbinger;

import com.vincenthuto.hemomancy.common.item.harbinger.bloodline.UnsignedLedgerItem;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.*;
import com.vincenthuto.hemomancy.common.event.worldevent.FoundingFaneSavedData;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.ProfessionalHarbingerEntity;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.succession.SuccessionResidents;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.succession.SuccessionSavedData;
import com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteNpcTravel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/**
 * Client → Server: The ledger GUI sends an action request.
 * <p>
 * Actions:
 * <ul>
	 *   <li>0 = Call the line's successors (must be inside the bloodline's Founding Fane; NQ-10-5 A)</li>
	 *   <li>1 = Recall to the fane recall point (from anywhere)</li>
	 *   <li>2 = Set fane recall point to current position (leader only, must be inside the fane)</li>
 * </ul>
 */
public class PacketLedgerAction implements CustomPacketPayload {
	public static final Type<PacketLedgerAction> TYPE = new Type<>(Hemomancy.rloc("packet_ledger_action"));
	public static final StreamCodec<FriendlyByteBuf, PacketLedgerAction> STREAM_CODEC = StreamCodec.of(PacketLedgerAction::encode, PacketLedgerAction::decode);

	public static final int ACTION_SUMMON_NPCS = 0;
	public static final int ACTION_RECALL_TO_LODGE = 1;
	public static final int ACTION_SET_RECALL_POINT = 2;
	public static final int ACTION_DISBAND_BLOODLINE = 3;
	/** A member leaves the line (PT-36); the leader is refused (NQ-11-6). */
	public static final int ACTION_LEAVE_BLOODLINE = 4;

	private final int action;

	public PacketLedgerAction(int action) {
		this.action = action;
	}

	public static void encode(FriendlyByteBuf buf, PacketLedgerAction msg) {
		buf.writeInt(msg.action);
	}

	public static PacketLedgerAction decode(FriendlyByteBuf buf) {
		return new PacketLedgerAction(buf.readInt());
	}

	public static void handle(final PacketLedgerAction msg, final IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			Player packetPlayer = ctx.player();
			if (!(packetPlayer instanceof ServerPlayer player)) return;
			// The ledger screen only opens from the item, so every action needs it in hand (F-6).
			if (ServerboundGuards.heldItem(player, UnsignedLedgerItem.class).isEmpty()) return;

			var volume = HemoCapabilityAccess.getBloodVolume(player);
			switch (msg.action) {
				case ACTION_SUMMON_NPCS -> handleNpcSummon(player, volume);
				case ACTION_RECALL_TO_LODGE -> handleLodgeRecall(player, volume);
				case ACTION_SET_RECALL_POINT -> handleSetRecallPoint(player, volume);
				case ACTION_DISBAND_BLOODLINE -> handleDisbandBloodline(player, volume);
				case ACTION_LEAVE_BLOODLINE -> BloodlineMembership.leave(player);
			}
		});
	}

	// ── Action Handlers (moved from UnsignedLedgerItem) ──

	private static UUID getFaneOwner(Bloodline bloodline, ServerPlayer player) {
		return bloodline.isValid() ? bloodline.getLeaderUUID() : player.getUUID();
	}

	private static boolean isInsideOwnedFane(ServerPlayer player, UUID ownerUuid) {
		if (!(player.level() instanceof ServerLevel currentLevel)) {
			return false;
		}
		return FoundingFaneSavedData.get(currentLevel).isWithinFane(ownerUuid, player.blockPosition());
	}

	private static ServerLevel findPreferredFaneLevel(ServerPlayer player, UUID ownerUuid) {
		if (player.level() instanceof ServerLevel currentLevel
				&& FoundingFaneSavedData.get(currentLevel).hasFane(ownerUuid)) {
			return currentLevel;
		}

		ServerLevel overworld = player.server.overworld();
		if (FoundingFaneSavedData.get(overworld).hasFane(ownerUuid)) {
			return overworld;
		}

		for (ServerLevel level : player.server.getAllLevels()) {
			if (FoundingFaneSavedData.get(level).hasFane(ownerUuid)) {
				return level;
			}
		}
		return null;
	}

	/**
	 * Calls the line's successors to the player inside the Fane. Only successors answer (NQ-10-5 A, 2026-11-25): a
	 * Harbinger pledged from an outpost is a pool bond and stays at its outpost, so the ledger never loads an outpost
	 * or moves anyone from one. A successor already holding a rite station is left there.
	 */
	private static void handleNpcSummon(ServerPlayer player, IBloodVolume volume) {
		Bloodline bloodline = volume.getBloodLine();

		if (!bloodline.isValid()) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.summon.no_bloodline")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
			return;
		}

		UUID faneOwner = getFaneOwner(bloodline, player);
		if (!isInsideOwnedFane(player, faneOwner)) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.summon.not_in_lodge")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
			return;
		}

		ServerLevel sLevel = player.serverLevel();
		var residents = SuccessionSavedData.get(sLevel).residents;
		int successors = 0;
		int summoned = 0;
		int unavailable = 0;
		for (UUID npcUUID : bloodline.getNpcMemberUUIDs()) {
			if (!residents.containsKey(npcUUID)) continue;
			successors++;
			Entity found = sLevel.getEntity(npcUUID);
			if (found != null && found.distanceTo(player) < 16.0) continue;
			if (found instanceof ProfessionalHarbingerEntity npc && SuccessionResidents.helper(npc)
					&& !CardinalRiteNpcTravel.assigned(sLevel, npcUUID)) {
				npc.getNavigation().stop();
				npc.teleportTo(player.getX() + (player.getRandom().nextDouble() - 0.5) * 3.0, player.getY(),
						player.getZ() + (player.getRandom().nextDouble() - 0.5) * 3.0);
				summoned++;
			} else {
				unavailable++;
			}
		}

		if (successors == 0) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.summon.no_npcs")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
			return;
		}
		if (summoned > 0) {
			sLevel.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
					SoundSource.PLAYERS, 1.0f, 0.7f);
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.summon.success", summoned)
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
					false);
		} else if (unavailable == 0) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.summon.already_near")
							.withStyle(ChatFormatting.GRAY),
					false);
		}
		if (unavailable > 0) {
			player.displayClientMessage(Component.translatable(
					"hemomancy.ledger.summon.unavailable")
					.withStyle(ChatFormatting.DARK_RED), false);
		}
	}

	private static void handleLodgeRecall(ServerPlayer player, IBloodVolume volume) {
		Bloodline bloodline = volume.getBloodLine();

		if (!bloodline.isValid()) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.recall.no_bloodline")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
			return;
		}

		UUID faneOwner = getFaneOwner(bloodline, player);
		ServerLevel targetLevel = findPreferredFaneLevel(player, faneOwner);
		if (targetLevel == null) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.recall.no_lodge")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
			return;
		}

		FoundingFaneSavedData data = FoundingFaneSavedData.get(targetLevel);
		BlockPos recall = data.getRecallPoint(faneOwner);
		if (recall == null) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.recall.no_lodge")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
			return;
		}

		player.teleportTo(targetLevel,
				recall.getX() + 0.5, recall.getY() + 1.0, recall.getZ() + 0.5,
				player.getYRot(), player.getXRot());

		targetLevel.playSound(null, recall, SoundEvents.ENDERMAN_TELEPORT,
				SoundSource.PLAYERS, 1.0f, 0.7f);
		player.displayClientMessage(
				Component.translatable("hemomancy.ledger.recall.success")
						.withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
				false);
	}

	private static void handleSetRecallPoint(ServerPlayer player, IBloodVolume volume) {
		Bloodline bloodline = volume.getBloodLine();

		if (!bloodline.isValid()) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.recall.no_bloodline")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
			return;
		}

		if (!bloodline.canManage(player.getUUID())) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.recall.not_leader")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
			return;
		}

		UUID faneOwner = getFaneOwner(bloodline, player);
		if (!(player.level() instanceof ServerLevel currentLevel)) {
			return;
		}
		FoundingFaneSavedData data = FoundingFaneSavedData.get(currentLevel);

		if (data.setRecallPoint(faneOwner, player.blockPosition())) {
			player.level().playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN,
					SoundSource.PLAYERS, 1.0f, 1.0f);
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.recall.point_set")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
					false);
		} else {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.recall.out_of_range")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
		}
	}

	private static void handleDisbandBloodline(ServerPlayer player, IBloodVolume volume) {
		Bloodline bloodline = volume.getBloodLine();

		if (!bloodline.isValid()) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.disband.no_bloodline")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
			return;
		}

		if (!bloodline.canManage(player.getUUID())) {
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.disband.not_leader")
							.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
					false);
			return;
		}

		ServerLevel overworld = player.server.overworld();
		BloodlineSavedData savedData = BloodlineSavedData.get(overworld);
		Bloodline globalLine = savedData.getBloodline(bloodline.getBloodlineUUID());
		if (globalLine == null) {
			BloodlineDisbandHelper.removeOwnedFanes(player.server, bloodline);
			volume.setBloodLine(Bloodline.NOBLOODLINE);
			BloodVolumeEvents.syncVolume(player, volume);
			BloodlineDisbandHelper.burnBloodlineLedgers(player, bloodline);
			player.displayClientMessage(
					Component.translatable("hemomancy.ledger.disband.missing")
							.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
					false);
			return;
		}

		var dissolved = BloodlineMembership.dissolve(player.server, globalLine, BloodlineMembership.Dissolution.DISBAND, player,
				member -> member.getUUID().equals(player.getUUID()) ? null
						: Component.translatable("hemomancy.ledger.disband.member_notice", player.getName().getString())
								.withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));

		player.displayClientMessage(
				Component.translatable("hemomancy.ledger.disband.success", dissolved.players(), dissolved.npcs())
						.withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
				false);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

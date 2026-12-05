package com.vincenthuto.hemomancy.common.network.capa.harbinger;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to the players tracking a player: whether that player has their Crasis Gauge raised to look at it
 * (2026-12-03). Watchers see the arm come up; never the reading. Sent on each raise and lower and when a tracker
 * starts seeing the player ({@code CrasisGlancePresence}).
 */
public record PacketSyncCrasisGlance(int entityId, boolean raised) implements CustomPacketPayload {
	public static final Type<PacketSyncCrasisGlance> TYPE = new Type<>(Hemomancy.rloc("sync_crasis_glance"));
	public static final StreamCodec<FriendlyByteBuf, PacketSyncCrasisGlance> STREAM_CODEC = StreamCodec.of(
			(buffer, packet) -> {
				buffer.writeVarInt(packet.entityId());
				buffer.writeBoolean(packet.raised());
			},
			buffer -> new PacketSyncCrasisGlance(buffer.readVarInt(), buffer.readBoolean()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

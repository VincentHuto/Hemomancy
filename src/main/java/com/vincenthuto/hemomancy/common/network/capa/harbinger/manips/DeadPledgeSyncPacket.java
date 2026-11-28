package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to owner (blood moveset, stage 3): the Dead Pledge's two counts, what is pledged under an open pledge and what
 * is owed and falling due, whether a pledge is open, and the ticks before the guard key may raise a new one. Sent only on
 * change ({@code DeadPledgeTally}'s {@code LastSent}); the guard cell's two fills and the client's guard pose read it.
 */
public record DeadPledgeSyncPacket(float pledged, float owed, boolean open, int lockoutTicks) implements CustomPacketPayload {
	public static final Type<DeadPledgeSyncPacket> TYPE = new Type<>(Hemomancy.rloc("dead_pledge_sync"));
	public static final StreamCodec<FriendlyByteBuf, DeadPledgeSyncPacket> STREAM_CODEC = StreamCodec.of(
			(buffer, packet) -> {
				buffer.writeFloat(packet.pledged());
				buffer.writeFloat(packet.owed());
				buffer.writeBoolean(packet.open());
				buffer.writeVarInt(packet.lockoutTicks());
			},
			buffer -> new DeadPledgeSyncPacket(buffer.readFloat(), buffer.readFloat(), buffer.readBoolean(), buffer.readVarInt()));

	public DeadPledgeSyncPacket {
		pledged = Float.isFinite(pledged) ? Math.max(0.0F, pledged) : 0.0F;
		owed = Float.isFinite(owed) ? Math.max(0.0F, owed) : 0.0F;
		lockoutTicks = Math.max(0, lockoutTicks);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

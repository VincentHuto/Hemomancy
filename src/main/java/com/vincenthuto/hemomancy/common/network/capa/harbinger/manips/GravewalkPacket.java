package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to the walker and everyone tracking them (blood moveset, stage 3): a Gravewalk changed phase. {@code phase} is
 * the ordinal of {@code GravewalkRules.Phase} (sink, passage, lying, rising, done); {@code startTick} the game tick the
 * walk was pressed; {@code dirX}, {@code dirZ} its heading laid flat. The client hides the body while it is under, holds
 * the walker's own crawl pose, and draws the mound from it.
 */
public record GravewalkPacket(int entityId, int phase, long startTick, float dirX, float dirZ) implements CustomPacketPayload {
	public static final Type<GravewalkPacket> TYPE = new Type<>(Hemomancy.rloc("gravewalk"));
	public static final StreamCodec<FriendlyByteBuf, GravewalkPacket> STREAM_CODEC = StreamCodec.of(
			(buffer, packet) -> {
				buffer.writeVarInt(packet.entityId());
				buffer.writeVarInt(packet.phase());
				buffer.writeVarLong(packet.startTick());
				buffer.writeFloat(packet.dirX());
				buffer.writeFloat(packet.dirZ());
			},
			buffer -> new GravewalkPacket(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarLong(), buffer.readFloat(),
					buffer.readFloat()));

	public GravewalkPacket {
		phase = Math.max(0, phase);
		dirX = Float.isFinite(dirX) ? dirX : 0.0F;
		dirZ = Float.isFinite(dirZ) ? dirZ : 0.0F;
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

package com.vincenthuto.hemomancy.common.network.cortical;

import java.util.Optional;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to one player: a Cortical Storm strike leaves synaptic node {@code from} for the cloud and, when {@code to} is
 * present, comes back down to that node. The client stages the bounce from {@code seed}. Ambience only, sent by
 * {@code CorticalArcManager} to the scanned player alone.
 */
public record CorticalStormStrikePacket(BlockPos from, Optional<BlockPos> to, long seed) implements CustomPacketPayload {
	public static final Type<CorticalStormStrikePacket> TYPE = new Type<>(Hemomancy.rloc("cortical_storm_strike"));
	public static final StreamCodec<FriendlyByteBuf, CorticalStormStrikePacket> STREAM_CODEC = StreamCodec.of(
			(buffer, packet) -> {
				buffer.writeBlockPos(packet.from());
				buffer.writeBoolean(packet.to().isPresent());
				packet.to().ifPresent(buffer::writeBlockPos);
				buffer.writeLong(packet.seed());
			},
			buffer -> new CorticalStormStrikePacket(buffer.readBlockPos(),
					buffer.readBoolean() ? Optional.of(buffer.readBlockPos()) : Optional.empty(), buffer.readLong()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

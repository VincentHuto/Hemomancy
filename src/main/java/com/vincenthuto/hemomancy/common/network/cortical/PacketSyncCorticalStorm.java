package com.vincenthuto.hemomancy.common.network.cortical;

import java.util.ArrayList;
import java.util.List;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalCloudBanks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to one player: the Cortical Storm's anchor, the nearest Drift Mind (its centre column and height), with the
 * archipelago's island and hub nodes and the cables between them, from which the client plans its cloud banks; or none
 * ({@code present} false). Sent by {@code CorticalStormSync} only when it changes.
 */
public record PacketSyncCorticalStorm(boolean present, int x, int y, int z, List<CorticalCloudBanks.Node> nodes,
		List<CorticalCloudBanks.Cable> cables) implements CustomPacketPayload {
	public static final Type<PacketSyncCorticalStorm> TYPE = new Type<>(Hemomancy.rloc("sync_cortical_storm"));
	public static final StreamCodec<FriendlyByteBuf, PacketSyncCorticalStorm> STREAM_CODEC = StreamCodec.of(
			PacketSyncCorticalStorm::write, PacketSyncCorticalStorm::read);

	public PacketSyncCorticalStorm {
		nodes = List.copyOf(nodes);
		cables = List.copyOf(cables);
	}

	/** No storm. */
	public static PacketSyncCorticalStorm none() {
		return new PacketSyncCorticalStorm(false, 0, 0, 0, List.of(), List.of());
	}

	private static void write(FriendlyByteBuf buffer, PacketSyncCorticalStorm packet) {
		buffer.writeBoolean(packet.present());
		buffer.writeVarInt(packet.x());
		buffer.writeVarInt(packet.y());
		buffer.writeVarInt(packet.z());
		buffer.writeVarInt(packet.nodes().size());
		for (CorticalCloudBanks.Node node : packet.nodes()) {
			buffer.writeVarInt(node.x());
			buffer.writeVarInt(node.y());
			buffer.writeVarInt(node.z());
			buffer.writeVarInt(node.radius());
			buffer.writeVarInt(node.depth());
			buffer.writeBoolean(node.hub());
		}
		buffer.writeVarInt(packet.cables().size());
		for (CorticalCloudBanks.Cable cable : packet.cables()) {
			buffer.writeVarInt(cable.from());
			buffer.writeVarInt(cable.to());
		}
	}

	private static PacketSyncCorticalStorm read(FriendlyByteBuf buffer) {
		boolean present = buffer.readBoolean();
		int x = buffer.readVarInt();
		int y = buffer.readVarInt();
		int z = buffer.readVarInt();
		int count = Math.min(buffer.readVarInt(), 512);
		List<CorticalCloudBanks.Node> nodes = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			nodes.add(new CorticalCloudBanks.Node(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
					buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean()));
		}
		int cableCount = Math.min(buffer.readVarInt(), 1024);
		List<CorticalCloudBanks.Cable> cables = new ArrayList<>(cableCount);
		for (int i = 0; i < cableCount; i++) {
			cables.add(new CorticalCloudBanks.Cable(buffer.readVarInt(), buffer.readVarInt()));
		}
		return new PacketSyncCorticalStorm(present, x, y, z, nodes, cables);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

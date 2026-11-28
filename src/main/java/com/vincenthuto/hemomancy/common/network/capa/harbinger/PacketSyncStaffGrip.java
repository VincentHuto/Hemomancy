package com.vincenthuto.hemomancy.common.network.capa.harbinger;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to the players tracking a player: how that player holds the Living Staff (blood moveset, stage 1). The grip
 * is drawn while the player stands idle, when no verb presence is sent, so it goes on its own: when a tracker starts
 * seeing the player and when the grip changes ({@code StaffGripPresence}).
 */
public record PacketSyncStaffGrip(int entityId, StaffGrip grip) implements CustomPacketPayload {
	public static final Type<PacketSyncStaffGrip> TYPE = new Type<>(Hemomancy.rloc("sync_staff_grip"));
	public static final StreamCodec<FriendlyByteBuf, PacketSyncStaffGrip> STREAM_CODEC = StreamCodec.of(
			(buffer, packet) -> {
				buffer.writeVarInt(packet.entityId());
				buffer.writeEnum(packet.grip());
			},
			buffer -> new PacketSyncStaffGrip(buffer.readVarInt(), buffer.readEnum(StaffGrip.class)));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

package com.vincenthuto.hemomancy.common.network.capa.harbinger;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.entity.menagerie.MenagerieLeash;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;
import java.util.UUID;

/**
 * Server to the players tracking a creature: who leads it on the Tendon Line, or that nobody does. The keeper's client
 * decides the line's unasked lead and haul with it (blood moveset, stage 2), as the server does.
 */
public record PacketSyncMenagerieLeash(int entityId, Optional<UUID> keeper) implements CustomPacketPayload {
	public static final Type<PacketSyncMenagerieLeash> TYPE = new Type<>(Hemomancy.rloc("sync_menagerie_leash"));
	public static final StreamCodec<FriendlyByteBuf, PacketSyncMenagerieLeash> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, PacketSyncMenagerieLeash::entityId,
			ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), PacketSyncMenagerieLeash::keeper,
			PacketSyncMenagerieLeash::new);

	public static void handle(PacketSyncMenagerieLeash packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			Entity entity = context.player().level().getEntity(packet.entityId());
			if (entity != null) MenagerieLeash.mirror(entity, packet.keeper().orElse(null));
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

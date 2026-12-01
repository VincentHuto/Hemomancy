package com.vincenthuto.hemomancy.common.network.weaponart;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to the wielder and everyone tracking them: a weapon-art move began at {@code startTick} (level game time), so
 * every client plays it from the same clock. An empty {@code moveId} ends whatever the wielder was playing.
 */
public record WeaponArtCuePacket(int entityId, String moveId, long startTick, int link, float charge)
		implements CustomPacketPayload {
	public static final Type<WeaponArtCuePacket> TYPE = new Type<>(Hemomancy.rloc("weapon_art_cue"));
	public static final StreamCodec<FriendlyByteBuf, WeaponArtCuePacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, WeaponArtCuePacket::entityId,
			ByteBufCodecs.STRING_UTF8, WeaponArtCuePacket::moveId,
			ByteBufCodecs.VAR_LONG, WeaponArtCuePacket::startTick,
			ByteBufCodecs.VAR_INT, WeaponArtCuePacket::link,
			ByteBufCodecs.FLOAT, WeaponArtCuePacket::charge,
			WeaponArtCuePacket::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

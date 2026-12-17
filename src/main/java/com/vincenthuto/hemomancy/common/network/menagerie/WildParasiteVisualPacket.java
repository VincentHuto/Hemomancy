package com.vincenthuto.hemomancy.common.network.menagerie;

import com.vincenthuto.hemomancy.Hemomancy;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

public record WildParasiteVisualPacket(int entityId, UUID host, String kind) implements CustomPacketPayload {
    public static final Type<WildParasiteVisualPacket> TYPE = new Type<>(Hemomancy.rloc("wild_parasite_visual"));
    public static final StreamCodec<ByteBuf, WildParasiteVisualPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WildParasiteVisualPacket::entityId,
            UUIDUtil.STREAM_CODEC, WildParasiteVisualPacket::host,
            ByteBufCodecs.stringUtf8(16), WildParasiteVisualPacket::kind,
            WildParasiteVisualPacket::new);

    @Override public Type<WildParasiteVisualPacket> type() { return TYPE; }
}

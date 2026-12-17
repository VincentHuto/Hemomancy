package com.vincenthuto.hemomancy.common.network.menagerie;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SamplingMountInput(int flags) implements CustomPacketPayload {
    public static final Type<SamplingMountInput> TYPE = new Type<>(Hemomancy.rloc("sampling_mount_input"));
    public static final StreamCodec<io.netty.buffer.ByteBuf, SamplingMountInput> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, SamplingMountInput::flags, SamplingMountInput::new);

    @Override public Type<SamplingMountInput> type() { return TYPE; }

    public static void handle(SamplingMountInput message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer rider && ServerboundGuards.activePlayer(rider)
                    && rider.getVehicle() instanceof SamplingMountEntity mount) {
                mount.steer(rider, message.flags());
            }
        });
    }
}

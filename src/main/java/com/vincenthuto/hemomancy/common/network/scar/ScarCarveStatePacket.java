package com.vincenthuto.hemomancy.common.network.scar;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The owner's carve as their client draws it, sent on every change: whether the cut is open, the scar, the layer being
 * cut (1-based), the layers already kept, the current layer's open cells and the strays still showing (one bit per
 * cell, {@code row * 8 + col}), and the look the blade's window is centred on. A closing state has {@code open} false.
 */
public record ScarCarveStatePacket(boolean open, ResourceLocation scarId, int layer, int carvedLayers, long opened,
		long strays, float yaw0, float pitch0, ItemStack consumedOffering) implements CustomPacketPayload {
	public static final Type<ScarCarveStatePacket> TYPE = new Type<>(Hemomancy.rloc("scar_carve_state"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ScarCarveStatePacket> STREAM_CODEC = StreamCodec.of(
			(buf, msg) -> {
				buf.writeBoolean(msg.open);
				buf.writeResourceLocation(msg.scarId);
				buf.writeVarInt(msg.layer);
				buf.writeVarInt(msg.carvedLayers);
				buf.writeLong(msg.opened);
				buf.writeLong(msg.strays);
				buf.writeFloat(msg.yaw0);
				buf.writeFloat(msg.pitch0);
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, msg.consumedOffering);
			},
			buf -> new ScarCarveStatePacket(buf.readBoolean(), buf.readResourceLocation(), buf.readVarInt(),
					buf.readVarInt(), buf.readLong(), buf.readLong(), buf.readFloat(), buf.readFloat(),
					ItemStack.OPTIONAL_STREAM_CODEC.decode(buf)));

	/** The carve on this scar has ended, keeping {@code carvedLayers}. */
	public static ScarCarveStatePacket closed(ResourceLocation scarId, int carvedLayers) {
		return new ScarCarveStatePacket(false, scarId, 0, carvedLayers, 0L, 0L, 0.0F, 0.0F, ItemStack.EMPTY);
	}

	public ScarCarveStatePacket withOffering(ItemStack stack) {
		return new ScarCarveStatePacket(open, scarId, layer, carvedLayers, opened, strays, yaw0, pitch0, stack);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

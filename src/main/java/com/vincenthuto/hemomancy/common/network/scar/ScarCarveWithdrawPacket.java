package com.vincenthuto.hemomancy.common.network.scar;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarving;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.VivianiteScalpelItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Asks the server to close the sending player's open carve. */
public record ScarCarveWithdrawPacket() implements CustomPacketPayload {
	public static final ScarCarveWithdrawPacket INSTANCE = new ScarCarveWithdrawPacket();
	public static final Type<ScarCarveWithdrawPacket> TYPE = new Type<>(Hemomancy.rloc("scar_carve_withdraw"));
	public static final StreamCodec<FriendlyByteBuf, ScarCarveWithdrawPacket> STREAM_CODEC = StreamCodec.unit(INSTANCE);

	public static void handle(ScarCarveWithdrawPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (!(context.player() instanceof ServerPlayer player) || !ScarCarving.active(player)) return;
			ScarCarving.withdraw(player);
			if (player.getUseItem().getItem() instanceof VivianiteScalpelItem) player.releaseUsingItem();
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

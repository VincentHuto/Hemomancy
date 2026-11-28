package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: the flick key (G) was pressed (weapon forms in the moveset, 2026-11-28). Paced to one press per
 * two ticks; the flick's own lockout is the service's. The press is {@link FormFlick#press}.
 */
public record FormFlickPacket() implements CustomPacketPayload {
	public static final FormFlickPacket INSTANCE = new FormFlickPacket();
	public static final Type<FormFlickPacket> TYPE = new Type<>(Hemomancy.rloc("form_flick"));
	public static final StreamCodec<FriendlyByteBuf, FormFlickPacket> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	private static final String RATE_KEY = "form_flick";
	private static final int RATE_INTERVAL_TICKS = 2;

	public static void handle(FormFlickPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (!(context.player() instanceof ServerPlayer player) || !ServerboundGuards.activePlayer(player)
					|| !ServerboundRateLimiter.tryAcquire(player, RATE_KEY, RATE_INTERVAL_TICKS)) {
				return;
			}
			FormFlick.press(player);
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

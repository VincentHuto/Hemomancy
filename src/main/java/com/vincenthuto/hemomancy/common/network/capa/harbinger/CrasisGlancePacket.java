package com.vincenthuto.hemomancy.common.network.capa.harbinger;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.CrasisGlancePresence;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: the wearer raised or lowered their Crasis Gauge to look at it (2026-12-03). The glance itself is
 * the client's; the server only keeps whether the wrist is up, for watchers. Paced to one change per two ticks.
 */
public record CrasisGlancePacket(boolean raised) implements CustomPacketPayload {
	public static final Type<CrasisGlancePacket> TYPE = new Type<>(Hemomancy.rloc("crasis_glance"));
	public static final StreamCodec<FriendlyByteBuf, CrasisGlancePacket> STREAM_CODEC =
			ByteBufCodecs.BOOL.map(CrasisGlancePacket::new, CrasisGlancePacket::raised).cast();
	private static final String RATE_KEY = "crasis_glance";
	private static final int RATE_INTERVAL_TICKS = 2;

	public static void handle(CrasisGlancePacket packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (context.player() instanceof ServerPlayer player) apply(player, packet.raised());
		});
	}

	/**
	 * A raise from a living, active player, paced; a lower always, from anyone: a wrist left up for watchers (by a dead
	 * player's lower being refused, say) would be wrong for as long as it stayed.
	 */
	public static void apply(ServerPlayer player, boolean raised) {
		if (!raised) {
			CrasisGlancePresence.raise(player, false);
			return;
		}
		if (!ServerboundGuards.activePlayer(player) || !ServerboundRateLimiter.tryAcquire(player, RATE_KEY, RATE_INTERVAL_TICKS)) return;
		CrasisGlancePresence.raise(player, true);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

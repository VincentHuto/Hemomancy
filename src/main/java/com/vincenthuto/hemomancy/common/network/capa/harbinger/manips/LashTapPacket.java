package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: the attack button went down with the Living Staff in the weapon grip and nothing being held: the
 * light strike (blood moveset, stage 1). Carries nothing: the server decides from its own record of the player's grip,
 * family, look, blood and tap cooldown, through {@link MovesetDispatcher#light}; a cell hand or an empty hand never
 * strikes, whatever the client sent. Paced to one every four ticks.
 */
public record LashTapPacket() implements CustomPacketPayload {
	public static final LashTapPacket INSTANCE = new LashTapPacket();
	public static final Type<LashTapPacket> TYPE = new Type<>(Hemomancy.rloc("lash_tap"));
	public static final StreamCodec<FriendlyByteBuf, LashTapPacket> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	private static final String RATE_KEY = "lash_tap";
	private static final int RATE_INTERVAL_TICKS = 4;

	public static void handle(LashTapPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (!(context.player() instanceof ServerPlayer player) || !ServerboundGuards.activePlayer(player)
					|| player.isUsingItem() || !Moveset.weaponGrip(player)
					|| !ServerboundRateLimiter.tryAcquire(player, RATE_KEY, RATE_INTERVAL_TICKS)) {
				return;
			}
			MovesetDispatcher.light(player);
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

package com.vincenthuto.hemomancy.common.network.weaponart;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: the attack button went down with a weapon-art item in the main hand (and not aimed at a block it
 * digs). Carries nothing: the server decides the link from its own session through {@link WeaponArtService#press}.
 */
public record WeaponArtPressPacket() implements CustomPacketPayload {
	public static final WeaponArtPressPacket INSTANCE = new WeaponArtPressPacket();
	public static final Type<WeaponArtPressPacket> TYPE = new Type<>(Hemomancy.rloc("weapon_art_press"));
	public static final StreamCodec<FriendlyByteBuf, WeaponArtPressPacket> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	private static final String RATE_KEY = "weapon_art_press";
	private static final int RATE_INTERVAL_TICKS = 2;

	public static void handle(WeaponArtPressPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (!(context.player() instanceof ServerPlayer player) || !ServerboundGuards.activePlayer(player)
					|| player.isUsingItem() || !(player.getMainHandItem().getItem() instanceof WeaponArtItem)
					|| !ServerboundRateLimiter.tryAcquire(player, RATE_KEY, RATE_INTERVAL_TICKS)) {
				return;
			}
			WeaponArtService.press(player);
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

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
 * Client to server: the flick key went down with a weapon whose state the flick changes (the People's Steeple's mode).
 * The server checks the hand itself and changes the state through {@link WeaponArtService#toggle}.
 */
public record WeaponStateTogglePacket() implements CustomPacketPayload {
	public static final WeaponStateTogglePacket INSTANCE = new WeaponStateTogglePacket();
	public static final Type<WeaponStateTogglePacket> TYPE = new Type<>(Hemomancy.rloc("weapon_state_toggle"));
	public static final StreamCodec<FriendlyByteBuf, WeaponStateTogglePacket> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	private static final String RATE_KEY = "weapon_state_toggle";
	private static final int RATE_INTERVAL_TICKS = 10;

	public static void handle(WeaponStateTogglePacket packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (!(context.player() instanceof ServerPlayer player) || !ServerboundGuards.activePlayer(player)
					|| player.isUsingItem()
					|| !(player.getMainHandItem().getItem() instanceof WeaponArtItem art)
					|| !art.togglesOnFlick(player.getMainHandItem())
					|| !ServerboundRateLimiter.tryAcquire(player, RATE_KEY, RATE_INTERVAL_TICKS)) {
				return;
			}
			WeaponArtService.toggle(player);
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.RadialSelection;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The cycle key: a living player's press, at most once a tick (the selection may cast through Quick Caster), goes to
 * {@link RadialSelection#cycle}.
 */
public class ChangeSelectedManipPacket implements CustomPacketPayload {

	public static final Type<ChangeSelectedManipPacket> TYPE = new Type<>(Hemomancy.rloc("change_selected_manip_packet"));
	public static final StreamCodec<FriendlyByteBuf, ChangeSelectedManipPacket> STREAM_CODEC = StreamCodec.of(ChangeSelectedManipPacket::encode, ChangeSelectedManipPacket::decode);
	private static final String RATE_KEY = "change_selected_manip";
	/** One press a tick: the most the cycle key sends, a click being read once a client tick. */
	private static final int RATE_INTERVAL_TICKS = 1;

	public static ChangeSelectedManipPacket decode(final FriendlyByteBuf buffer) {
		buffer.readByte();
		return new ChangeSelectedManipPacket(buffer.readFloat());
	}

	public static void encode(final FriendlyByteBuf buffer, final ChangeSelectedManipPacket message) {
		buffer.writeByte(0);
		buffer.writeFloat(message.parTick);
	}

	public static void handle(final ChangeSelectedManipPacket message, final IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			if (!(ctx.player() instanceof ServerPlayer player) || !ServerboundGuards.activePlayer(player)
					|| !ServerboundRateLimiter.tryAcquire(player, RATE_KEY, RATE_INTERVAL_TICKS)) return;
			RadialSelection.cycle(player);
		});
	}

	float parTick;

	public ChangeSelectedManipPacket() {
	}

	public ChangeSelectedManipPacket(float par) {
		this.parTick = par;
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

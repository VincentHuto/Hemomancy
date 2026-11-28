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
 * The radial's pick of the one selected memory: the index of a known, equipped memory, or {@link #PLAIN_BLOOD} for
 * the centre, which selects nothing. It never changes the Staff's moveset. A living player's pick, at most once a tick (a pick may cast through Quick Caster), goes to
 * {@link RadialSelection#choose}.
 */
public class UpdateCurrentManipPacket implements CustomPacketPayload {

	public static final Type<UpdateCurrentManipPacket> TYPE = new Type<>(Hemomancy.rloc("update_current_manip_packet"));
	public static final StreamCodec<FriendlyByteBuf, UpdateCurrentManipPacket> STREAM_CODEC = StreamCodec.of(UpdateCurrentManipPacket::encode, UpdateCurrentManipPacket::decode);
	private static final String RATE_KEY = "update_current_manip";
	/** One pick a tick: the most a click on the radial sends. */
	private static final int RATE_INTERVAL_TICKS = 1;

	/** The index the radial's centre sends: select nothing, so R casts nothing and the target decides the verbs. */
	public static final int PLAIN_BLOOD = RadialSelection.NOTHING;

	private final int selected;

	public UpdateCurrentManipPacket(int selectedIn) {
		this.selected = selectedIn;
	}

	public static void handle(final UpdateCurrentManipPacket msg, final IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			if (!(ctx.player() instanceof ServerPlayer player) || !ServerboundGuards.activePlayer(player)
					|| !ServerboundRateLimiter.tryAcquire(player, RATE_KEY, RATE_INTERVAL_TICKS)) return;
			RadialSelection.choose(player, msg.selected);
		});
	}

	public static UpdateCurrentManipPacket decode(FriendlyByteBuf buf) {
		return new UpdateCurrentManipPacket(buf.readInt());
	}

	public static void encode(FriendlyByteBuf buf, UpdateCurrentManipPacket msg) {
		buf.writeInt(msg.selected);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

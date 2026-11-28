package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSelection;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: a button went down on the Living Staff in the open grip (blood moveset, stage 1), so the use that
 * follows channels that button's verb: the use button Projection, the attack button Absorption. Sent just ahead of the
 * use itself, which arrives after it on the same connection. Only the active verb changes: the selection stays, nothing
 * is conjured, and a channel already running is never turned. Refused outside the open grip, whatever the client sent.
 * Paced to one a tick.
 */
public record StaffVerbPacket(Verb verb) implements CustomPacketPayload {
	public static final Type<StaffVerbPacket> TYPE = new Type<>(Hemomancy.rloc("staff_verb"));
	public static final StreamCodec<FriendlyByteBuf, StaffVerbPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BYTE.map(Verb::byId, verb -> (byte) verb.ordinal()), StaffVerbPacket::verb,
			StaffVerbPacket::new);
	private static final String RATE_KEY = "staff_verb";
	private static final int RATE_INTERVAL_TICKS = 1;

	public static void handle(StaffVerbPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (!(context.player() instanceof ServerPlayer player)
					|| !ServerboundRateLimiter.tryAcquire(player, RATE_KEY, RATE_INTERVAL_TICKS)) {
				return;
			}
			accept(player, packet.verb());
		});
	}

	/**
	 * Sets {@code verb} active for the open grip's next use: only for a living player holding the Staff open and not
	 * already using an item. Returns whether it was taken.
	 */
	public static boolean accept(ServerPlayer player, Verb verb) {
		if (verb == null || !ServerboundGuards.activePlayer(player) || player.isUsingItem() || !Moveset.openGrip(player)) {
			return false;
		}
		VerbSelection.set(player, verb);
		return true;
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

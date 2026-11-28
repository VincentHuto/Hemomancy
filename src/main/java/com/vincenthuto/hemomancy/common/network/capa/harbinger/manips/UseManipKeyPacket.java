package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.SelectedCasts;
import com.vincenthuto.hemomancy.common.manipulation.SelectedCasts.Action;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * R (the owner's correction, 2026-11-27): casts the one selected memory ({@link SelectedCasts#use}). A living player's
 * press is paced once a tick per action, the most a held key sends: a charged key held at full charge repeats its cast
 * each client tick until the cast is taken, and those repeats are refused by the cast's own charge clock anyway. A stop
 * always lands, as a released movement key does, so a channel never outlives its key.
 */
public class UseManipKeyPacket implements CustomPacketPayload {

	public static final Type<UseManipKeyPacket> TYPE = new Type<>(Hemomancy.rloc("use_manip_key_packet"));
	public static final StreamCodec<FriendlyByteBuf, UseManipKeyPacket> STREAM_CODEC = StreamCodec.of(UseManipKeyPacket::encode, UseManipKeyPacket::decode);
	/** One press a tick for each action. */
	private static final int RATE_INTERVAL_TICKS = 1;
	private static final String[] RATE_KEYS = rateKeys();

	public static UseManipKeyPacket decode(final FriendlyByteBuf buffer) {
		Action action = Action.byId(buffer.readUnsignedByte());
		return new UseManipKeyPacket(action, buffer.readFloat());
	}

	public static void encode(final FriendlyByteBuf buffer, final UseManipKeyPacket message) {
		buffer.writeByte(message.action.ordinal());
		buffer.writeFloat(message.parTick);
	}

	public static void handle(final UseManipKeyPacket message, final IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			if (!(ctx.player() instanceof ServerPlayer player)) return;
			if (message.action != Action.STOP_CONTINUOUS && (!ServerboundGuards.activePlayer(player)
					|| !ServerboundRateLimiter.tryAcquire(player, RATE_KEYS[message.action.ordinal()], RATE_INTERVAL_TICKS))) return;
			SelectedCasts.use(player, message.action, message.parTick);
		});
	}

	private static String[] rateKeys() {
		String[] keys = new String[Action.values().length];
		for (Action action : Action.values()) {
			keys[action.ordinal()] = "use_manip_key." + action.name().toLowerCase(java.util.Locale.ROOT);
		}
		return keys;
	}

	private final Action action;
	private final float parTick;

	/** A cast of the selected memory, as R sends it. */
	public UseManipKeyPacket() {
		this(Action.CAST, 0.0F);
	}

	/** A cast of the selected memory with a reported charge. */
	public UseManipKeyPacket(float par) {
		this(Action.CAST, par);
	}

	private UseManipKeyPacket(Action action, float par) {
		this.action = action;
		this.parTick = par;
	}

	/** A cast of the selected memory with the charge the client held. */
	public static UseManipKeyPacket cast(float chargeTicks) {
		return new UseManipKeyPacket(Action.CAST, chargeTicks);
	}

	/** Starts the selected continuous memory. */
	public static UseManipKeyPacket startContinuous() {
		return new UseManipKeyPacket(Action.START_CONTINUOUS, 0.0F);
	}

	/** Stops whatever continuous memory is channelled; a player channels one at a time. */
	public static UseManipKeyPacket stopContinuous() {
		return new UseManipKeyPacket(Action.STOP_CONTINUOUS, 0.0F);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

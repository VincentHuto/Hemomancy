package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: the movement key moved (blood moveset, stage 1). {@code PRESS} is the key going down (or, with the
 * rush only on a tap, a short tap ending) with the walking input as a flat world direction, and what the client
 * already did with the body ({@link MoveStrike.Prediction}: nothing, plain blood's rush, or its school's move);
 * {@code LATCH} is the key still held after the latch delay (with {@code SCHOOL} when the client began a school hold's
 * motion); {@code RELEASE} is the key coming up after a latch. The server decides the rest from its own reading of the player through {@link MoveService}, which
 * refuses a cell hand, an empty hand and the open grip whatever was sent. A press and a latch are each paced to one
 * every two ticks; a release only ever lets go, so it is never dropped. A press or latch the client sent as its school's
 * guess that is dropped here, or not given to the school move, is answered with one correction
 * ({@code MovePressDeclinedPacket}), so a guess never outlives the server's refusal.
 */
public record MovesetMovePacket(Action action, float directionX, float directionZ, MoveStrike.Prediction prediction)
		implements CustomPacketPayload {
	public enum Action {
		PRESS, LATCH, RELEASE;

		static Action byId(int id) {
			return id >= 0 && id < values().length ? values()[id] : RELEASE;
		}
	}

	public static final Type<MovesetMovePacket> TYPE = new Type<>(Hemomancy.rloc("moveset_move"));
	public static final StreamCodec<FriendlyByteBuf, MovesetMovePacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BYTE.map(Action::byId, action -> (byte) action.ordinal()), MovesetMovePacket::action,
			ByteBufCodecs.FLOAT, MovesetMovePacket::directionX, ByteBufCodecs.FLOAT, MovesetMovePacket::directionZ,
			ByteBufCodecs.BYTE.map(MoveStrike.Prediction::byId, prediction -> (byte) prediction.ordinal()),
			MovesetMovePacket::prediction, MovesetMovePacket::new);
	private static final String PRESS_RATE_KEY = "moveset_move_press";
	private static final String LATCH_RATE_KEY = "moveset_move_latch";
	private static final int RATE_INTERVAL_TICKS = 2;

	/** The key went down with {@code direction} as the walking input; {@code prediction} is what the client moved. */
	public static MovesetMovePacket press(Vec3 direction, MoveStrike.Prediction prediction) {
		return new MovesetMovePacket(Action.PRESS, (float) direction.x, (float) direction.z, prediction);
	}

	public static MovesetMovePacket latch() {
		return latch(MoveStrike.Prediction.NONE);
	}

	/** The key still held at the latch delay; {@code prediction} is {@code SCHOOL} when the client began a school hold's motion. */
	public static MovesetMovePacket latch(MoveStrike.Prediction prediction) {
		return new MovesetMovePacket(Action.LATCH, 0.0F, 0.0F, prediction);
	}

	public static MovesetMovePacket release() {
		return new MovesetMovePacket(Action.RELEASE, 0.0F, 0.0F, MoveStrike.Prediction.NONE);
	}

	public MovesetMovePacket {
		prediction = prediction == null ? MoveStrike.Prediction.NONE : prediction;
	}

	/** The walking input as sent, flat and no longer than one. */
	public Vec3 direction() {
		Vec3 direction = new Vec3(directionX, 0.0D, directionZ);
		return direction.lengthSqr() > 1.0D ? direction.normalize() : direction;
	}

	public static void handle(MovesetMovePacket packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (!(context.player() instanceof ServerPlayer player)) return;
			// A press or latch dropped here still ends a school motion the client guessed with it.
			if (!ServerboundGuards.activePlayer(player)) {
				MoveService.refused(player, packet.prediction());
				return;
			}
			switch (packet.action()) {
				case PRESS -> {
					if (!ServerboundGuards.finite(packet.directionX(), packet.directionZ())
							|| !ServerboundRateLimiter.tryAcquire(player, PRESS_RATE_KEY, RATE_INTERVAL_TICKS)) {
						MoveService.refused(player, packet.prediction());
						return;
					}
					MoveService.press(player, packet.direction(), packet.prediction());
				}
				case LATCH -> {
					if (!ServerboundRateLimiter.tryAcquire(player, LATCH_RATE_KEY, RATE_INTERVAL_TICKS)) {
						MoveService.refused(player, packet.prediction());
						return;
					}
					MoveService.latch(player, packet.prediction());
				}
				case RELEASE -> MoveService.release(player);
			}
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

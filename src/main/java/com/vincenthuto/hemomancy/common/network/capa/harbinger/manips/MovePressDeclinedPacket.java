package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to owner (blood moveset, stage 3): a school motion the owner's client is guessing ends here. Sent when a press
 * or a latch the client guessed as its school's movement move was refused or dropped (the server's plain rush or latch
 * follows), when the server ends a school hold itself (a yield, the answer changing), and when a school move ends a
 * motion the client carries ({@code MoveService.stopGuess}). The client stops the motion it guessed
 * ({@code MoveStrike.declined}). {@code readyInTicks} is the school move's own wait before it would take a press again
 * ({@code MoveStrike.readyIn}), for the client's cooldown mirror. The one correction every school move shares; no school
 * sends a stop of its own.
 */
public record MovePressDeclinedPacket(int readyInTicks) implements CustomPacketPayload {
	public static final Type<MovePressDeclinedPacket> TYPE = new Type<>(Hemomancy.rloc("move_press_declined"));
	public static final StreamCodec<FriendlyByteBuf, MovePressDeclinedPacket> STREAM_CODEC = StreamCodec.of(
			(buffer, packet) -> buffer.writeVarInt(packet.readyInTicks()),
			buffer -> new MovePressDeclinedPacket(buffer.readVarInt()));

	public MovePressDeclinedPacket {
		readyInTicks = Math.max(0, readyInTicks);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

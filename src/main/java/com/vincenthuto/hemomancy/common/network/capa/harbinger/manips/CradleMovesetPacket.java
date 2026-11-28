package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.CradleMoveset;
import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server, from the Staff Cradle (the owner's correction, 2026-11-27): set the Staff's active Temper, or the
 * heavy family a Temper plays. Taken only from a living player with the Cradle open and their Staff seated in it, at
 * most once a tick; the server's {@link CradleMoveset#request} decides. {@code temper} is the Temper's ordinal, or
 * {@link #NO_TEMPER} for plain blood.
 */
public record CradleMovesetPacket(int op, int temper, String familyId) implements CustomPacketPayload {
	public static final Type<CradleMovesetPacket> TYPE = new Type<>(Hemomancy.rloc("cradle_moveset"));
	public static final int NO_TEMPER = -1;
	public static final StreamCodec<FriendlyByteBuf, CradleMovesetPacket> STREAM_CODEC = StreamCodec.of(
			(buf, packet) -> {
				buf.writeByte(packet.op);
				buf.writeByte(packet.temper);
				buf.writeUtf(packet.familyId, 128);
			},
			buf -> new CradleMovesetPacket(buf.readByte(), buf.readByte(), buf.readUtf(128)));
	private static final String RATE_KEY = "cradle_moveset";
	private static final int RATE_INTERVAL_TICKS = 1;

	public CradleMovesetPacket {
		familyId = familyId == null ? "" : familyId;
	}

	/** Sets the active Temper; {@code null} for plain blood. */
	public static CradleMovesetPacket temper(EnumBloodTemper temper) {
		return new CradleMovesetPacket(CradleMoveset.Op.TEMPER.ordinal(), temper == null ? NO_TEMPER : temper.ordinal(), "");
	}

	/** Chooses {@code familyId} as {@code temper}'s heavy; blank clears the choice. */
	public static CradleMovesetPacket heavy(EnumBloodTemper temper, String familyId) {
		return new CradleMovesetPacket(CradleMoveset.Op.HEAVY.ordinal(), temper == null ? NO_TEMPER : temper.ordinal(), familyId);
	}

	/** Makes {@code temper} active with {@code familyId} as its heavy, in one request. */
	public static CradleMovesetPacket activate(EnumBloodTemper temper, String familyId) {
		return new CradleMovesetPacket(CradleMoveset.Op.ACTIVATE.ordinal(), temper == null ? NO_TEMPER : temper.ordinal(), familyId);
	}

	public static void handle(CradleMovesetPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (!(context.player() instanceof ServerPlayer player) || !ServerboundGuards.activePlayer(player)) return;
			StaffCradleMenu menu = ServerboundGuards.menu(player, StaffCradleMenu.class);
			CradleMoveset.Op op = CradleMoveset.Op.byId(packet.op);
			if (op == null || menu == null || !menu.seatsStaffOf(player)
					|| !ServerboundRateLimiter.tryAcquire(player, RATE_KEY, RATE_INTERVAL_TICKS)) return;
			EnumBloodTemper temper = packet.temper >= 0 && packet.temper < EnumBloodTemper.values().length
					? EnumBloodTemper.values()[packet.temper] : null;
			if (packet.temper != NO_TEMPER && temper == null) return;
			CradleMoveset.request(player, op, temper, packet.familyId);
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

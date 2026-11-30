package com.vincenthuto.hemomancy.common.network.capa.harbinger;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public class PacketSyncChamberOfWill implements CustomPacketPayload {
	public static final Type<PacketSyncChamberOfWill> TYPE =
			new Type<>(Hemomancy.rloc("packet_sync_chamber_of_will"));
	public static final StreamCodec<FriendlyByteBuf, PacketSyncChamberOfWill> STREAM_CODEC =
			StreamCodec.of(PacketSyncChamberOfWill::encode, PacketSyncChamberOfWill::decode);

	private final ResourceLocation skyTheme;
	private final int tier;
	private final int radius;
	private final int qliphothPomesConsumed;
	private final boolean skyCracked;

	public PacketSyncChamberOfWill(ResourceLocation skyTheme, int tier, int radius, int qliphothPomesConsumed,
			boolean skyCracked) {
		this.skyTheme = skyTheme != null ? skyTheme : ChamberOfWillManager.THEME_WILL_DEFAULT;
		this.tier = tier;
		this.radius = radius;
		this.qliphothPomesConsumed = Math.max(0, Math.min(9, qliphothPomesConsumed));
		this.skyCracked = skyCracked;
	}

	public static void encode(FriendlyByteBuf buf, PacketSyncChamberOfWill msg) {
		buf.writeResourceLocation(msg.skyTheme);
		buf.writeInt(msg.tier);
		buf.writeInt(msg.radius);
		buf.writeInt(msg.qliphothPomesConsumed);
		buf.writeBoolean(msg.skyCracked);
	}

	public static PacketSyncChamberOfWill decode(FriendlyByteBuf buf) {
		return new PacketSyncChamberOfWill(buf.readResourceLocation(), buf.readInt(), buf.readInt(), buf.readInt(),
				buf.readBoolean());
	}

	public ResourceLocation skyTheme() {
		return skyTheme;
	}

	public int tier() {
		return tier;
	}

	public int radius() {
		return radius;
	}

	public int qliphothPomesConsumed() {
		return qliphothPomesConsumed;
	}

	/** Whether the owner's Mind Spike has cracked their Chamber's sky. */
	public boolean skyCracked() {
		return skyCracked;
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

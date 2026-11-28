package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.moveset.EntryEquip;
import com.vincenthuto.hemomancy.common.menu.tile.functional.MnemonicReliquaryMenu;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client → Server packet to equip or unequip an entry of the radial's pool, the player's limited manipulation slots.
 * {@link EntryEquip#request} decides whether the entry may be carried and whether it fits. Sent only by the Mnemonic
 * Reliquary's screen, so it is taken only from a living player with the Reliquary open; server grants equip through the
 * service, never this payload.
 */
public class EquipManipulationPacket implements CustomPacketPayload {

	public static final Type<EquipManipulationPacket> TYPE = new Type<>(Hemomancy.rloc("equip_manipulation_packet"));
	public static final StreamCodec<FriendlyByteBuf, EquipManipulationPacket> STREAM_CODEC = StreamCodec.of(EquipManipulationPacket::encode, EquipManipulationPacket::decode);

	private final String manipName;
	private final boolean equip; // true = equip, false = unequip

	public EquipManipulationPacket(String manipName, boolean equip) {
		this.manipName = manipName;
		this.equip = equip;
	}

	public static void encode(FriendlyByteBuf buf, EquipManipulationPacket msg) {
		buf.writeUtf(msg.manipName);
		buf.writeBoolean(msg.equip);
	}

	public static EquipManipulationPacket decode(FriendlyByteBuf buf) {
		return new EquipManipulationPacket(buf.readUtf(), buf.readBoolean());
	}

	public static void handle(final EquipManipulationPacket msg, final IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			if (!(ctx.player() instanceof ServerPlayer serverPlayer) || !ServerboundGuards.activePlayer(serverPlayer)
					|| ServerboundGuards.menu(serverPlayer, MnemonicReliquaryMenu.class) == null) return;
			EntryEquip.request(serverPlayer, msg.manipName, msg.equip);
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

package com.vincenthuto.hemomancy.common.network.capa.harbinger.manips;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import com.vincenthuto.hemomancy.common.network.ServerboundGuards;
import com.vincenthuto.hemomancy.common.util.ServerboundRateLimiter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server, from the Staff Cradle's moveset panel (2026-11-27; the Reliquary's fan before it): choose the form
 * a mastery family's one entry answers with, or clear the choice when {@code formId} is blank or the baseline. Variants
 * are chosen only at the Cradle, so its menu must be open with the player's Staff seated, and a choice is taken at most
 * once a tick. The server's {@link FamilyEntries#choose} decides: the family must be known and the form one of its own,
 * unlocked.
 */
public record ChooseFamilyVariantPacket(String baselineId, String formId) implements CustomPacketPayload {
	public static final Type<ChooseFamilyVariantPacket> TYPE = new Type<>(Hemomancy.rloc("choose_family_variant"));
	public static final StreamCodec<FriendlyByteBuf, ChooseFamilyVariantPacket> STREAM_CODEC = StreamCodec.of(
			(buf, packet) -> {
				buf.writeUtf(packet.baselineId, 128);
				buf.writeUtf(packet.formId, 128);
			},
			buf -> new ChooseFamilyVariantPacket(buf.readUtf(128), buf.readUtf(128)));

	public ChooseFamilyVariantPacket {
		baselineId = baselineId == null ? "" : baselineId;
		formId = formId == null ? "" : formId;
	}

	public static void handle(ChooseFamilyVariantPacket packet, IPayloadContext context) {
		context.enqueueWork(() -> {
			if (!(context.player() instanceof ServerPlayer player) || !ServerboundGuards.activePlayer(player)) return;
			StaffCradleMenu menu = ServerboundGuards.menu(player, StaffCradleMenu.class);
			if (menu == null || !menu.seatsStaffOf(player)
					|| !ServerboundRateLimiter.tryAcquire(player, "choose_family_variant", 1)) {
				return;
			}
			FamilyEntries.choose(player, packet.baselineId, packet.formId);
		});
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}

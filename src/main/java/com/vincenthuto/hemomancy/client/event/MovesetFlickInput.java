package com.vincenthuto.hemomancy.client.event;

import com.vincenthuto.hemomancy.client.registry.KeyMappings;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.FormFlickPacket;
import com.vincenthuto.hemomancy.common.network.weaponart.WeaponStateTogglePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * The flick key on the owner's client (weapon forms in the moveset, 2026-11-28), ticked from {@code ClientInputEvents}:
 * each press sends one {@link FormFlickPacket}, and the client stamps its own guess of the flick so the moveset HUD sweeps
 * the lockout. The server decides; this client never changes the hand itself.
 */
public final class MovesetFlickInput {
	private MovesetFlickInput() {
	}

	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		boolean pressed = false;
		while (KeyMappings.movesetFlick.consumeClick()) pressed = true;
		if (!pressed || player == null || minecraft.screen != null) return;
		com.vincenthuto.hemomancy.client.player.CrasisGlance.cancel();
		if (player.getMainHandItem().getItem() instanceof WeaponArtItem art && art.togglesOnFlick(player.getMainHandItem())) {
			// A weapon whose mode the flick changes (the People's Steeple) takes the key from the Staff's flick.
			PacketHandler.sendToServer(WeaponStateTogglePacket.INSTANCE);
			return;
		}
		FormFlick.predictPress(player);
		PacketHandler.sendToServer(FormFlickPacket.INSTANCE);
	}

	/** Forgets the client's flick guess, as on leaving a world. */
	public static void clear() {
		FormFlick.clearClientGuess();
	}
}

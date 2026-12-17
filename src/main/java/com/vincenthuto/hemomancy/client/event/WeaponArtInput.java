package com.vincenthuto.hemomancy.client.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.player.WeaponArtClientState;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.weaponart.WeaponArtPressPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

/**
 * The attack button with a weapon-art item in the main hand is a light press, not vanilla's swing: the local player
 * starts its guess at the move and the server decides ({@link WeaponArtPressPacket}). A weapon that digs, aimed at a
 * block, mines as usual, and anything aimed at that is not a creature (an end crystal, a boat) is struck the vanilla way.
 * A weapon that {@linkplain WeaponArtItem#repeatsWhileHeld repeats while held} keeps pressing while the button is down:
 * once the move playing has struck, the next press goes, and the server starts it as that move ends.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class WeaponArtInput {
	/** A held press waits this long past a move's end for the server's cue of the next before it presses again. */
	private static final int HELD_RETRY_TICKS = 4;
	/** The move a held attack already pressed the next one for, so each move asks once. */
	private static WeaponArtClientState.Cue heldPressedFor;

	private WeaponArtInput() {
	}

	@SubscribeEvent
	public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
		if (!event.isAttack()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.screen != null || mc.player.isUsingItem() || mc.player.isSpectator()) return;
		ItemStack stack = mc.player.getMainHandItem();
		if (!(stack.getItem() instanceof WeaponArtItem art)) return;
		if (staysVanilla(mc, stack, art)) return;
		event.setSwingHand(false);
		event.setCanceled(true);
		if (!art.wouldClaimPress(mc.player, stack)) WeaponArtClientState.predict(mc.player);
		PacketHandler.sendToServer(WeaponArtPressPacket.INSTANCE);
	}

	/** Holding the attack button with a weapon that repeats: the next press, paced by the moves themselves. */
	@SubscribeEvent
	public static void onClientTick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.screen != null || !mc.options.keyAttack.isDown() || mc.player.isUsingItem()
				|| mc.player.isSpectator()) {
			heldPressedFor = null;
			return;
		}
		ItemStack stack = mc.player.getMainHandItem();
		if (!(stack.getItem() instanceof WeaponArtItem art) || !art.repeatsWhileHeld(stack) || staysVanilla(mc, stack, art)) {
			return;
		}
		long now = mc.player.level().getGameTime();
		WeaponArtClientState.Cue cue = WeaponArtClientState.cue(mc.player);
		WeaponMove playing = cue == null ? null : art.moveset(stack).byId(cue.moveId()).orElse(null);
		if (playing != null && now < cue.start() + playing.total()) {
			// Struck already: ask for the next now, and the server queues it to start as this one ends.
			if (now >= cue.start() + playing.windup() + playing.strike() && !cue.equals(heldPressedFor)) {
				heldPressedFor = cue;
				PacketHandler.sendToServer(WeaponArtPressPacket.INSTANCE);
			}
			return;
		}
		// The next is asked for: wait a little for the server's cue of it before pressing again.
		if (playing != null && cue.equals(heldPressedFor) && now < cue.start() + playing.total() + HELD_RETRY_TICKS) return;
		heldPressedFor = null;
		WeaponArtClientState.predict(mc.player);
		PacketHandler.sendToServer(WeaponArtPressPacket.INSTANCE);
	}

	/** A digging weapon aimed at a block mines it, and anything aimed at that is not a creature is struck the vanilla way. */
	private static boolean staysVanilla(Minecraft mc, ItemStack stack, WeaponArtItem art) {
		HitResult aimed = mc.hitResult;
		boolean onEntity = aimed instanceof EntityHitResult;
		return WeaponArtRules.clickStaysVanilla(aimed != null && aimed.getType() == HitResult.Type.BLOCK, art.digs(stack),
				onEntity, onEntity && ((EntityHitResult) aimed).getEntity() instanceof LivingEntity);
	}
}

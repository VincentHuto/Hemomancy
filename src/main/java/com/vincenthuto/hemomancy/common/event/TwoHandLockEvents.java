package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Holds the busy off hand of a two-handed weapon ({@link TwoHandLock}) on both sides: no click, no use, no swap. The
 * off-hand stack is never touched, only refused.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class TwoHandLockEvents {
	private TwoHandLockEvents() {
	}

	private static boolean busyOffHand(LivingEntity entity, InteractionHand hand) {
		return hand == InteractionHand.OFF_HAND && TwoHandLock.locked(entity);
	}

	@SubscribeEvent
	public static void rightClickItem(PlayerInteractEvent.RightClickItem event) {
		if (!busyOffHand(event.getEntity(), event.getHand())) return;
		event.setCancellationResult(InteractionResult.FAIL);
		event.setCanceled(true);
	}

	@SubscribeEvent
	public static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (!busyOffHand(event.getEntity(), event.getHand())) return;
		event.setCancellationResult(InteractionResult.FAIL);
		event.setCanceled(true);
	}

	@SubscribeEvent
	public static void entityInteract(PlayerInteractEvent.EntityInteract event) {
		if (!busyOffHand(event.getEntity(), event.getHand())) return;
		event.setCancellationResult(InteractionResult.FAIL);
		event.setCanceled(true);
	}

	@SubscribeEvent
	public static void entityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
		if (!busyOffHand(event.getEntity(), event.getHand())) return;
		event.setCancellationResult(InteractionResult.FAIL);
		event.setCanceled(true);
	}

	@SubscribeEvent
	public static void useStart(LivingEntityUseItemEvent.Start event) {
		LivingEntity entity = event.getEntity();
		if (TwoHandLock.locked(entity) && event.getItem() == entity.getOffhandItem()) event.setCanceled(true);
	}

	/** A use begun before the lock held (a shield raised, then the spear drawn or scrolled to) ends with it. */
	@SubscribeEvent
	public static void playerTick(PlayerTickEvent.Post event) {
		TwoHandLock.releaseOffHand(event.getEntity());
	}

	@SubscribeEvent
	public static void swapHands(LivingSwapItemsEvent.Hands event) {
		if (TwoHandLock.locked(event.getEntity())) event.setCanceled(true);
	}
}

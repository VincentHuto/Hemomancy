package com.vincenthuto.hemomancy.common.manipulation.moveset;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * A Living weapon form's guard (blood moveset, stage 3): with a form out whose item has no sneak-use of its own
 * ({@link Moveset#formGuards}), sneak and use raises the guard slot's move, which is the form's Temper's school guard
 * when it is known and plain blood's block otherwise, run by {@link MovesetDispatcher#runHeld} as the Staff's guard is.
 * Each form item asks here first in its use, use tick, release, stop and use duration, so its own use never runs under
 * a guard and a guard never leaves its weapon's release behind (a spear's riptide, a crossbow's shot). While it is held
 * the guard walks at the guard's pace and is sent to onlookers as the Staff's is ({@link #channelling}).
 */
public final class FormGuard {
	/** How long a guard hold may last: as long as the button is held. */
	public static final int USE_TICKS = 72000;

	private FormGuard() {
	}

	/**
	 * The form item's use: a sneaking main-hand press with a form that guards begins the guard hold and returns its
	 * result; anything else returns null and the weapon's own use runs. Every press starts clean, so a hold left over
	 * from a lost stop never outlives its use.
	 */
	@Nullable
	public static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		MovesetHolds.end(player);
		ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !Moveset.formGuards(player)) return null;
		MovesetHolds.begin(player, MovesetSlot.GUARD);
		player.startUsingItem(hand);
		if (player instanceof ServerPlayer serverPlayer && Moveset.held(player, MovesetSlot.GUARD).isEmpty()) {
			GuardService.raise(serverPlayer);
		}
		return InteractionResultHolder.consume(stack);
	}

	/**
	 * Whether {@code player} channels a form's guard now, the form's use held in the main hand as the guard (BM-53): the
	 * verb channel reads it as the Staff's weapon grip, so the guard walks at its own pace and {@code VerbPresence} sends
	 * it to onlookers. Safe on both sides; for another player on this client the held slot is what their server sent.
	 */
	public static boolean channelling(Player player) {
		return player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND && Moveset.formGuards(player)
				&& MovesetHolds.held(player) == MovesetSlot.GUARD;
	}

	/** Whether {@code entity} holds a form's guard on this side now. */
	public static boolean holding(LivingEntity entity) {
		return entity instanceof Player player && MovesetHolds.holding(player) && MovesetHolds.held(player) == MovesetSlot.GUARD;
	}

	/**
	 * The form item's use tick: true while a guard hold runs, which it then ticks (or ends, when the form no longer
	 * guards); the weapon's own tick must not run.
	 */
	public static boolean tick(LivingEntity entity) {
		// Another player's guard on this client: their server keeps it, and the weapon's own tick must not run under it.
		if (entity instanceof Player watched && Moveset.onlooker(watched)) return channelling(watched);
		if (!holding(entity)) return false;
		Player player = (Player) entity;
		if (!Moveset.formGuards(player)) {
			player.stopUsingItem();
			return true;
		}
		if (player instanceof ServerPlayer serverPlayer) MovesetDispatcher.runHeld(serverPlayer);
		return true;
	}

	/** The form item's release: true when the use was a guard, which has nothing to release. */
	public static boolean release(LivingEntity entity) {
		return entity instanceof Player player && MovesetHolds.begun(player).filter(slot -> slot == MovesetSlot.GUARD).isPresent();
	}

	/** The form item's stop: a guard hold ends and the plain block lowers. */
	public static void stop(LivingEntity entity) {
		if (!(entity instanceof Player player) || MovesetHolds.begun(player).isEmpty()) return;
		MovesetHolds.end(player);
		if (player instanceof ServerPlayer serverPlayer) GuardService.lower(serverPlayer);
	}

	/** The form item's use duration: {@link #USE_TICKS} while a guard hold is begun, else the weapon's own. */
	public static int useDuration(LivingEntity entity, int own) {
		return entity instanceof Player player && MovesetHolds.begun(player).filter(slot -> slot == MovesetSlot.GUARD).isPresent()
				? USE_TICKS : own;
	}
}

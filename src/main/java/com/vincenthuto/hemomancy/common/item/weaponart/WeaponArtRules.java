package com.vincenthuto.hemomancy.common.item.weaponart;

import net.minecraft.util.Mth;

/** The pure rules of weapon arts: how a chain advances, how a hold charges, and which inputs a moveset claims. */
public final class WeaponArtRules {
	/** The charge a heavy released at its minimum hold lands with; full charge lands at 1. */
	public static final float MIN_CHARGE = .5F;

	private WeaponArtRules() {
	}

	/**
	 * The link a light press starts, given the link that last played and how long ago it ended (negative while it is
	 * still playing). Inside the last move's chain window the chain advances; after it, or after the last link, it
	 * starts over.
	 */
	public static int nextLink(int lastLink, int ticksSinceLastEnded, WeaponMove last, int chainLength) {
		if (lastLink + 1 >= chainLength) return 0;
		return ticksSinceLastEnded <= last.chainWindow() ? lastLink + 1 : 0;
	}

	/** A heavy's weight for a hold of {@code heldTicks}: 0 below the minimum, then {@link #MIN_CHARGE} to 1. */
	public static float chargeScale(float heldTicks, HeldMove held) {
		if (heldTicks < held.minHold()) return 0;
		int span = held.fullHold() - held.minHold();
		float t = span <= 0 ? 1 : Mth.clamp((heldTicks - held.minHold()) / span, 0, 1);
		return Mth.lerp(t, MIN_CHARGE, 1);
	}

	/** Sneak and hold use belongs to the weapon only when it has a channel or a guard of its own. */
	public static boolean claimsSneakUse(WeaponMoveset set) {
		return set.channel().isPresent() || set.guard().isPresent();
	}

	/**
	 * Whether a click with a weapon-art weapon stays vanilla's: a digging weapon aimed at a block mines it, and anything
	 * aimed at that is not a creature (an end crystal, a boat, an item frame) is struck the vanilla way so it still breaks.
	 */
	public static boolean clickStaysVanilla(boolean onBlock, boolean digs, boolean onEntity, boolean onLiving) {
		return onBlock && digs || onEntity && !onLiving;
	}

	/** Whether a change of state stamped at {@code stamp} (game time) is still playing at {@code now}. */
	public static boolean changing(Long stamp, long now, int ticks) {
		return stamp != null && now >= stamp && now - stamp < ticks;
	}

	/** The movement key belongs to the weapon only when it has a movement of its own. */
	public static boolean claimsMovement(WeaponMoveset set) {
		return set.movement().isPresent();
	}
}

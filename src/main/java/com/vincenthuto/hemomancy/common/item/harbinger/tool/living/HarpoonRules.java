package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

/**
 * The Living Harpoon's throw (2026-12-10), every number a first guess: how far the chained head flies, how fast it drags,
 * what each block of chain costs, and what a lodged head does. On land the range and both drag speeds are about a third
 * of what they are in water; the range is judged from where the thrower stood at the throw, a drag's speed from where
 * the dragged body is.
 */
public final class HarpoonRules {
	public static final double WATER_RANGE = 48, LAND_RANGE = 16, WATER_DRAG = 0.9, LAND_DRAG = 0.3, CHAIN_ML_PER_BLOCK = 5;
	/** How fast the head leaves the shaft, in blocks a tick, at a full draw (a trident's). */
	public static final double THROW_SPEED = 2.5;
	/** How long the use must be held before release throws, in ticks (a trident's). */
	public static final int MIN_DRAW_TICKS = 10;
	/** The thrown head's hit on a body (a trident's). */
	public static final float THROWN_DAMAGE = 8.0F;
	/** How fast the head reels back to the shaft, in blocks a tick. */
	public static final double REEL_SPEED = 2.0;
	/** Within this many blocks a drag has arrived, and a reeling head is home. */
	public static final double ARRIVAL = 1.5;
	/** A drag or a reel that has run this long ends: something stands in the way. */
	public static final int GIVE_UP_TICKS = 160;
	/** A lodged body that moves farther than this in one tick has teleported: the head lets go, charging nothing for the jump. */
	public static final double TELEPORT_JUMP = 8;
	/** A lodged or hauling chain longer than the throw's range plus this lets go, charging nothing beyond it. */
	public static final double LEASH_MARGIN = 4;

	/** What a lodged head does: drag the player to a block, wait for a second use on a movable body, or drag the player to a heavy one. */
	public enum Lodge { PLAYER_TO_BLOCK, AWAIT_PULL, PLAYER_TO_BODY }

	private HarpoonRules() {
	}

	/** How far the head flies before it reels, by where the thrower stood at the throw. */
	public static double range(boolean throwerInWater) {
		return throwerInWater ? WATER_RANGE : LAND_RANGE;
	}

	/** How fast a drag moves its body, in blocks a tick, by where the dragged body is. */
	public static double dragSpeed(boolean draggedBodyInWater) {
		return draggedBodyInWater ? WATER_DRAG : LAND_DRAG;
	}

	/** The blood a length of chain costs as it pays out. */
	public static double chainPrice(double blocksPaidOut) {
		return Math.max(0.0, blocksPaidOut) * CHAIN_ML_PER_BLOCK;
	}

	/** A block pulls the player to it; a body the mass may move waits for the second use; any other pulls the player to it. */
	public static Lodge lodge(boolean hitBlock, boolean bodyMovable) {
		if (hitBlock) return Lodge.PLAYER_TO_BLOCK;
		return bodyMovable ? Lodge.AWAIT_PULL : Lodge.PLAYER_TO_BODY;
	}
}

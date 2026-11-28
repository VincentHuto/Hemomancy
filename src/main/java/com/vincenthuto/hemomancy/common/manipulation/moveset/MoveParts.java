package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * What plain blood's movement key needs from the memories that own its parts ({@link MovePart}): how long the rush's
 * look plays, the cling's root, and the tendon line (its throw, its haul's pulse and the anchor it keeps). Registered
 * once in {@code ManipulationInit} ({@link Moveset#registerMoveParts}) beside the parts' owners, so {@link MoveService}
 * reaches them through what was registered, never by class.
 *
 * @param rushLookTicks how long the rush's look plays on the body
 * @param root          the cling's root, paid through the cling's owner
 * @param line          the tendon line's throw to an aimed face
 * @param reel          one pulse of the haul along the line
 * @param anchor        the line's anchor as the line keeps it
 */
public record MoveParts(int rushLookTicks, VerbSculpting root, VerbSculpting line, VerbSculpting reel, Anchor anchor) {
	public MoveParts {
		if (root == null || line == null || reel == null || anchor == null) {
			throw new IllegalArgumentException("the movement key needs its root, its line and the line's anchor");
		}
	}

	/** The tendon line's anchor, as the line keeps it. Safe on both sides where a client asks. */
	public interface Anchor {
		/** How far the line reaches for a face. */
		double reach(Player player);

		/** Whether the line holds an anchor now. */
		boolean rooted(Player player);

		/** How far the body is from the anchor. */
		double distanceToAnchor(Player player);

		/** The line lets go, quietly. Server only. */
		void loosen(ServerPlayer player);
	}
}

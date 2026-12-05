package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.common.item.unstained.tool.UnstainedWarhammerArtRules;

/**
 * How the Unstained Warhammer's moves look (two-handed since the owner's ruling of 2026-12-05: "more similar to the
 * Living Axe in use"). It rests in the unleashed axe's carry and plays the unleashed axe's own wide sweeps and its
 * two-handed hew into the ground, timed from the hammer's moves. The one-handed slam of weapon arts stage 3 (2026-12-04)
 * went with the second hand.
 */
public final class UnstainedWarhammerMotions {
	/** How high the slam is lifted before it comes down, as the axe's ground hew. */
	private static final float SLAM_LIFT = 3.0F;

	private UnstainedWarhammerMotions() {
	}

	public static void register() {
		WeaponArtMotions.register(UnstainedWarhammerArtRules.SWING.id(), LivingAxeMotions.sweep(UnstainedWarhammerArtRules.SWING, 1));
		WeaponArtMotions.register(UnstainedWarhammerArtRules.REVERSE_SWING.id(),
				LivingAxeMotions.sweep(UnstainedWarhammerArtRules.REVERSE_SWING, -1));
		WeaponArtMotions.register(UnstainedWarhammerArtRules.SLAM.id(),
				LivingAxeMotions.hew(UnstainedWarhammerArtRules.SLAM, SLAM_LIFT, true));
	}
}

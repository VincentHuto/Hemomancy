package com.vincenthuto.hemomancy.client.data;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.ItemSanguineConduit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.SanguineBlobItem;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import com.vincenthuto.hemomancy.config.HemoClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side state for the Sanguine Blob cosmetic.
 * Tracks the position, jiggle phase and swing stretch of the floating blood orb.
 * Ticked every client tick from {@link com.vincenthuto.hemomancy.client.event.ClientTickEvents}.
 */
public class BloodBallClientData {

	/** Lerp factor used to smoothly drag the ball toward the look-target each tick. */
	private static final double FOLLOW_LERP = 0.25;

	/** How far ahead of the eye the ball orbits (blocks). */
	private static final double FOLLOW_DISTANCE = 2.5;

	private static Vec3 position = null;
	private static Vec3 prevPosition = null;
	private static float jigglePhase = 0f;

	/** Per-tick displacement of the ball while following the player (drives stretch). */
	private static Vec3 swingDelta = Vec3.ZERO;

	/**
	 * Returns {@code true} when the local player is holding a Sanguine Blob item
	 * in either hand and has reached Initiatory Degree 3 or higher.
	 */
	public static boolean isActive() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return false;
		Player player = mc.player;

		boolean holdsBlob = player.getMainHandItem().getItem() instanceof SanguineBlobItem
				|| player.getOffhandItem().getItem() instanceof SanguineBlobItem;
		boolean holdsConduit = player.getMainHandItem().getItem() instanceof ItemSanguineConduit
				|| player.getOffhandItem().getItem() instanceof ItemSanguineConduit;
		if (!holdsBlob && !(holdsConduit && bloodOrbConduitRendererEnabled())) return false;

		return ProgressionGates.hasDegree(player, 3);
	}

	private static boolean bloodOrbConduitRendererEnabled() {
		return HemoClientConfig.RENDER_BLOOD_ORB_RENDERER == null || HemoClientConfig.RENDER_BLOOD_ORB_RENDERER.get();
	}

	/** Current interpolated world-space position of the ball, or {@code null} if inactive. */
	public static Vec3 getPosition() {
		return position;
	}

	/** Previous tick's position, used for render interpolation. */
	public static Vec3 getPrevPosition() {
		return prevPosition;
	}

	/** Continuously advancing phase value driving the surface jiggle animation. */
	public static float getJigglePhase() {
		return jigglePhase;
	}

	/**
	 * Per-tick world-space displacement of the ball while following the player.
	 * Its length (blocks/tick) drives the stretch-while-swinging effect.
	 */
	public static Vec3 getSwingDelta() {
		return swingDelta;
	}

	/**
	 * Called once per client tick (END phase) from ClientTickEvents.
	 * Drives the follow-lerp.
	 */
	public static void tick() {
		jigglePhase += 0.08f;

		if (!isActive()) {
			reset();
			return;
		}

		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Player player = mc.player;

		Vec3 target = player.getEyePosition().add(player.getLookAngle().scale(FOLLOW_DISTANCE));
		if (position == null) {
			position = target;
			prevPosition = target;
			swingDelta = Vec3.ZERO;
		} else {
			prevPosition = position;
			position = position.lerp(target, FOLLOW_LERP);
			swingDelta = position.subtract(prevPosition);
		}
	}

	private static void reset() {
		position = null;
		prevPosition = null;
		swingDelta = Vec3.ZERO;
	}
}

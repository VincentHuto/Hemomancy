package com.vincenthuto.hemomancy.client.render.cinematic;

import javax.annotation.Nullable;

import net.minecraft.world.phys.Vec3;

/**
 * Something that may take the camera off the player for a frame: a boss scene's cinematic shot, or the scar carve's
 * view over the brain. {@link CameraTakeovers} asks each in order and the first to answer places the camera.
 */
public interface CameraTakeover {
	/** Where the camera stands this frame, or null when this takeover does not hold the camera. */
	@Nullable
	Vec3 position(float partialTick);

	/** The camera's {yaw, pitch, roll} in degrees this frame, or null when this takeover does not hold the camera. */
	@Nullable
	float[] angles(float partialTick);
}

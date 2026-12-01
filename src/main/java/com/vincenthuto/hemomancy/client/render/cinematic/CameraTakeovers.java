package com.vincenthuto.hemomancy.client.render.cinematic;

import java.util.List;

import javax.annotation.Nullable;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.player.WarpChairCamera;
import com.vincenthuto.hemomancy.client.render.world.scarcarve.ScarCarveView;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The ordered takeovers of the camera: boss scenes first, the scar carve second, a seated Somnolent Seat's view of
 * the sleeper third. They rarely run together; the order only says who wins if they ever did. {@code MixinCamera} places the camera from
 * {@link #position}, and {@link #turnCamera} sets its angles. The handler runs at high priority so the shakes other
 * handlers add on top of the view (a rite's impact, a boss scene's offsets) still land on a taken camera.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class CameraTakeovers {
	private static final List<CameraTakeover> ORDER = List.of(BossSceneClientEvents.TAKEOVER, ScarCarveView.TAKEOVER,
			WarpChairCamera.TAKEOVER);

	private CameraTakeovers() {
	}

	/** The camera's position this frame from the first takeover that holds it, or null when the player keeps it. */
	@Nullable
	public static Vec3 position(float partialTick) {
		for (CameraTakeover takeover : ORDER) {
			Vec3 position = takeover.position(partialTick);
			if (position != null) return position;
		}
		return null;
	}

	/** The camera's {yaw, pitch, roll} this frame from the first takeover that holds it, or null. */
	@Nullable
	public static float[] angles(float partialTick) {
		for (CameraTakeover takeover : ORDER) {
			float[] angles = takeover.angles(partialTick);
			if (angles != null) return angles;
		}
		return null;
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void turnCamera(ViewportEvent.ComputeCameraAngles event) {
		float[] angles = angles((float) event.getPartialTick());
		if (angles == null) return;
		event.setYaw(angles[0]);
		event.setPitch(angles[1]);
		event.setRoll(angles[2]);
	}
}

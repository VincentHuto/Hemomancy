package com.vincenthuto.hemomancy.client.render.item.harbinger;

import com.vincenthuto.hemomancy.client.model.item.LivingHarpoonModel;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Where each thrower's held Living Harpoon has its empty socket this frame (the owner, 2026-12-11): the chain pays out of
 * it. {@link LivingHarpoonItemRenderer} records the socket as it draws the held harpoon, from the very pose it draws
 * with, so the chain stays on the shaft through every pose (the draw, the follow-through, the line, the haul). Third
 * person keeps it as an offset from the thrower's drawn position; first person keeps it in view space and maps it onto
 * the world like {@link FirstPersonPalm}, so it lands on the pixel the first-person socket is drawn on at any field of
 * view and turns with the camera at once. Session state, cleared with the client session.
 */
public final class HarpoonSocket {
	private static final long STALE_NANOS = 150_000_000L;
	/** Model pixels: the top of the living tissue on the shaft's axis. */
	private static final Vector3f SOCKET = new Vector3f(LivingHarpoonModel.AXIS_X / 16F, LivingHarpoonModel.SOCKET_Y / 16F,
			LivingHarpoonModel.AXIS_Z / 16F);
	/** A recorded third-person socket farther than this from its thrower is an inventory doll's or a figurine's. */
	private static final double WORLD_REACH = 4.0D;

	private record Seen(boolean firstPerson, Vec3 at, long nanos) {
	}

	private static final Map<UUID, Seen> SEEN = new HashMap<>();

	private HarpoonSocket() {
	}

	/** Records the socket from the held harpoon's model pose (model pixels / 16, camera-relative world axes). */
	static void record(Player holder, boolean firstPerson, Matrix4f pose, float partialTick) {
		Vector3f posed = pose.transformPosition(SOCKET, new Vector3f());
		Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		Vec3 at;
		if (firstPerson) {
			Vec3 right = new Vec3(camera.getLeftVector()).scale(-1), up = new Vec3(camera.getUpVector()),
					ahead = new Vec3(camera.getLookVector());
			Vec3 offset = new Vec3(posed.x, posed.y, posed.z);
			at = new Vec3(offset.dot(right), offset.dot(up), -offset.dot(ahead));
		} else {
			at = camera.getPosition().add(posed.x, posed.y, posed.z).subtract(holder.getPosition(partialTick));
			if (at.lengthSqr() > WORLD_REACH * WORLD_REACH) return;
		}
		SEEN.put(holder.getUUID(), new Seen(firstPerson, at, System.nanoTime()));
	}

	/** The socket of {@code holder}'s harpoon in world space this frame, or null when it was not drawn just now. */
	@Nullable
	public static Vec3 of(Player holder, float partialTick) {
		Seen seen = SEEN.get(holder.getUUID());
		if (seen == null || System.nanoTime() - seen.nanos() > STALE_NANOS) return null;
		Minecraft mc = Minecraft.getInstance();
		// The holder's own eyes only: a review witness or spectated camera draws even the local player in third person.
		boolean firstPerson = holder == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
		if (seen.firstPerson() != firstPerson) return null;
		if (!firstPerson) return holder.getPosition(partialTick).add(seen.at());
		Camera camera = mc.gameRenderer.getMainCamera();
		Vec3 view = seen.at();
		return camera.getPosition().add(FirstPersonPalm.viewToWorld(new Vector3f((float) view.x, (float) view.y,
				(float) view.z), camera));
	}

	/** Where the main hand holds the harpoon when no drawn socket is known: in front of the weapon shoulder. */
	public static Vec3 hand(Player holder, float partialTick) {
		float bodyYaw = Mth.rotLerp(partialTick, holder.yBodyRotO, holder.yBodyRot) * Mth.DEG_TO_RAD;
		double side = holder.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? -0.36D : 0.36D;
		double forward = 0.3D;
		double x = -Mth.sin(bodyYaw) * forward + Mth.cos(bodyYaw) * side;
		double z = Mth.cos(bodyYaw) * forward + Mth.sin(bodyYaw) * side;
		return holder.getPosition(partialTick).add(x, holder.getBbHeight() * 0.58D, z);
	}

	public static void clear() {
		SEEN.clear();
	}
}

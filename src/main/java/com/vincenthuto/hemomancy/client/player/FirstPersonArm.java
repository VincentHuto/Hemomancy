package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws the local player's arm and sleeve in first person with the wrist at a chosen point, the arm reaching back
 * toward its shoulder. Used where a hand closes on something vanilla never draws a hand on.
 */
public final class FirstPersonArm {
	private FirstPersonArm() {
	}

	/** {@code grip} is in the hand event's pose space; {@code color} is ARGB, its alpha fading the arm. */
	public static void draw(PoseStack poses, MultiBufferSource buffers, int light, Vector3f grip, boolean right,
			int color) {
		draw(poses, buffers, light, grip, right, color, 1);
	}

	/** As {@link #draw}, the arm scaled about the wrist by {@code scale}, so a hand far in view stays out of the way. */
	public static void draw(PoseStack poses, MultiBufferSource buffers, int light, Vector3f grip, boolean right,
			int color, float scale) {
		var mc = Minecraft.getInstance();
		if (mc.player == null || mc.player.isInvisible()) return;
		var model = ((PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(mc.player)).getModel();
		var arm = right ? model.rightArm : model.leftArm;
		var sleeve = right ? model.rightSleeve : model.leftSleeve;
		var savedArm = arm.storePose();
		var savedSleeve = sleeve.storePose();
		boolean armVisible = arm.visible, sleeveVisible = sleeve.visible;
		poses.pushPose();
		try {
			var direction = new Vector3f(grip).sub(new Vector3f(right ? .45F : -.45F, -.65F, .05F)).normalize();
			poses.translate(grip.x, grip.y, grip.z);
			poses.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), direction));
			// Turn the skin's inner fist faces inward without changing the wrist anchor.
			poses.mulPose(Axis.YP.rotationDegrees(180));
			poses.scale(scale, scale, scale);
			poses.translate(0, -.625F, 0);
			arm.setPos(0, 0, 0);
			arm.setRotation(0, 0, 0);
			arm.visible = true;
			sleeve.copyFrom(arm);
			sleeve.visible = mc.player.isModelPartShown(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE);
			var vertices = buffers.getBuffer(RenderType.entityTranslucent(mc.player.getSkin().texture()));
			arm.render(poses, vertices, light, OverlayTexture.NO_OVERLAY, color);
			sleeve.render(poses, vertices, light, OverlayTexture.NO_OVERLAY, color);
		} finally {
			arm.loadPose(savedArm);
			sleeve.loadPose(savedSleeve);
			arm.visible = armVisible;
			sleeve.visible = sleeveVisible;
			poses.popPose();
		}
	}
}

package com.vincenthuto.hemomancy.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.armor.CrasisGaugeModel;
import com.vincenthuto.hemomancy.client.player.CrasisGlance;
import com.vincenthuto.hemomancy.client.render.gauge.CrasisFaceRenderer;
import com.vincenthuto.hemomancy.client.render.gauge.CrasisReadout;
import com.vincenthuto.hemomancy.client.render.layer.player.CrasisGaugeLayer;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.CrasisGauges;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/**
 * First person: the Crasis Gauge's glance (2026-12-03). While the wrist is raised the off-hand item is not drawn, and
 * the off-hand forearm comes up across the lower view, the gauge's face turned to the eye, rising and falling with the
 * glance. The main hand's own drawing is left to vanilla.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class CrasisGlanceHandEvents {
	/** The arm across the view: its length pointing inward, the gauge's outer side toward the eye. */
	private static final Quaternionf LEFT_ACROSS = new Quaternionf().setFromNormalized(new Matrix3f(0, 0, 1, 1, 0, 0, 0, 1, 0));
	private static final Quaternionf RIGHT_ACROSS = new Quaternionf().setFromNormalized(new Matrix3f(0, 0, -1, -1, 0, 0, 0, 1, 0));
	private static CrasisGaugeModel<AbstractClientPlayer> model;
	/** The raised arm's shoulder end, in the hand view's space, and how far below the view it starts. */
	private static final float PIVOT_X = 0.82F, PIVOT_Y = -0.26F, PIVOT_Z = -1.05F, DROP = 0.8F;
	/** The face centre and radius, in the hand view's space. */
	private static final float FACE_ALONG = CrasisGaugeModel.FACE_Y / 16.0F;
	private static final float FACE_OUT = (CrasisGaugeModel.FACE_X + 0.02F) / 16.0F;
	private static final float FACE_RADIUS = CrasisGaugeModel.FACE_RADIUS / 16.0F;

	private CrasisGlanceHandEvents() {
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void renderHand(RenderHandEvent event) {
		Minecraft mc = Minecraft.getInstance();
		AbstractClientPlayer player = mc.player;
		if (player == null || !CrasisGauges.worn(player)) return;
		float raised = CrasisGlance.progress(event.getPartialTick());
		if (raised <= 0.001F) return;
		if (event.getHand() == InteractionHand.OFF_HAND) {
			event.setCanceled(true);
			return;
		}
		boolean left = CrasisGauges.arm(player) == HumanoidArm.LEFT;
		var renderer = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player);
		var playerModel = renderer.getModel();
		var arm = left ? playerModel.leftArm : playerModel.rightArm;
		var sleeve = left ? playerModel.leftSleeve : playerModel.rightSleeve;
		var savedArm = arm.storePose();
		var savedSleeve = sleeve.storePose();
		PoseStack poses = event.getPoseStack();
		poses.pushPose();
		try {
			float side = left ? -1.0F : 1.0F;
			// From below the view up into its lower inner part.
			poses.translate(side * PIVOT_X, PIVOT_Y - (1.0F - raised) * DROP, PIVOT_Z);
			poses.mulPose(left ? LEFT_ACROSS : RIGHT_ACROSS);
			arm.setPos(0.0F, 0.0F, 0.0F);
			arm.setRotation(0.0F, 0.0F, 0.0F);
			sleeve.copyFrom(arm);
			var vertices = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
			arm.render(poses, vertices, event.getPackedLight(), OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
			sleeve.render(poses, vertices, event.getPackedLight(), OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
			if (model == null) model = CrasisGaugeLayer.bake();
			CrasisGaugeLayer.drawBracer(poses, event.getMultiBufferSource(), event.getPackedLight(), left, model);
		} finally {
			arm.loadPose(savedArm);
			sleeve.loadPose(savedSleeve);
			poses.popPose();
		}
		// The face, square to the eye where the bracer crosses the view: hot to the right, wet up.
		float side = left ? -1.0F : 1.0F;
		poses.pushPose();
		poses.translate(side * (PIVOT_X - FACE_ALONG), PIVOT_Y - (1.0F - raised) * DROP, PIVOT_Z + FACE_OUT);
		CrasisFaceRenderer.drawBacked(poses, event.getMultiBufferSource(), CrasisReadout.dialFor(player), FACE_RADIUS,
				raised);
		poses.popPose();
	}
}

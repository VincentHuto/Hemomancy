package com.vincenthuto.hemomancy.client.render.item.harbinger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.item.LivingAxeModel;
import com.vincenthuto.hemomancy.client.render.RenderTypeInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingAxeItem;
import com.vincenthuto.hutoslib.math.Quaternion;
import com.vincenthuto.hutoslib.math.Vector3;

import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class LivingAxeItemRenderer extends BlockEntityWithoutLevelRenderer {

	static final ResourceLocation TEXTURE = Hemomancy.rloc("textures/entity/model_living_axe_hand.png");

	public final LivingAxeModel axeModel;

	public LivingAxeItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet models) {
		super(dispatcher, models);
		axeModel = new LivingAxeModel(models.bakeLayer(LivingAxeModel.living_axe));
	}

	public LivingAxeModel getModel() {
		return axeModel;
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ms, MultiBufferSource buffers,
			int light, int overlay) {
		if (!(stack.getItem() instanceof LivingAxeItem)) {
			return;
		}
		ms.pushPose();
		if (context == ItemDisplayContext.GUI || context == ItemDisplayContext.FIXED
				|| context == ItemDisplayContext.GROUND) {
			frameAxe(ms, context);
		} else {
			ms.mulPose(new Quaternion(Vector3.XP, 180, true).toMoj());
			ms.mulPose(new Quaternion(Vector3.YP, 180, true).toMoj());
			ms.scale(0.65f, 0.65f, 0.65f);
			ms.translate(-0.6, 0.25, 0.25);
			if (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
					|| context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
				// Lean the long haft away from the eye so the head rides up past the hand instead of hiding the view.
				ms.mulPose(new Quaternion(Vector3.XP, 40, true).toMoj());
				ms.mulPose(new Quaternion(Vector3.ZP, -16, true).toMoj());
				// Turn the head about the haft so the blade faces forward, past the crosshair, not back at the eye.
				ms.mulPose(new Quaternion(Vector3.YP, 220, true).toMoj());
				ms.translate(0, 0.15, 0.2);
			}
		}
		VertexConsumer baseBuffer = buffers.getBuffer(axeModel.renderType(TEXTURE));
		axeModel.renderToBuffer(ms, baseBuffer, light, OverlayTexture.NO_OVERLAY, -1);
		FormFittingRenderer.render("axe", stack, ms, buffers, light, OverlayTexture.NO_OVERLAY);
		if (!LivingStaffMorphRenderer.isMorphBuffer(buffers)) {
			VertexConsumer glint = buffers.getBuffer(RenderTypeInit.getCrimsonGlint());
			axeModel.renderToBuffer(ms, glint, light, OverlayTexture.NO_OVERLAY, -1);
		}
		ms.popPose();
	}

	/** Lays the long axe across the slot corner to corner, head up and to the right, its blade turned to face out. */
	private static void frameAxe(PoseStack pose, ItemDisplayContext context) {
		float scale = context == ItemDisplayContext.GROUND ? 0.2F : 0.3F;
		pose.translate(0.5F, 0.5F, 0.5F);
		pose.mulPose(Axis.ZP.rotationDegrees(-42.0F));
		pose.mulPose(Axis.XP.rotationDegrees(180.0F));
		pose.mulPose(Axis.YP.rotationDegrees(90.0F));
		pose.scale(scale, scale, scale);
		// Centre the 64-pixel axe (heel at y 3, crown at y -61) a little toward its blade, which points along -z.
		pose.translate(1.5F / 16, 29.0F / 16, -5.5F / 16);
	}
}

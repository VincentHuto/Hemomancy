package com.vincenthuto.hemomancy.client.render.item.harbinger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.item.LivingSpearModel;
import com.vincenthuto.hemomancy.client.render.RenderTypeInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearItem;
import com.vincenthuto.hutoslib.math.Quaternion;
import com.vincenthuto.hutoslib.math.Vector3;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class LivingSpearItemRenderer extends BlockEntityWithoutLevelRenderer {

	static final ResourceLocation TEXTURE = Hemomancy.rloc("textures/entity/model_living_spear_hand.png");

	public final LivingSpearModel spearModel;

	public LivingSpearItemRenderer(BlockEntityRenderDispatcher p_172550_, EntityModelSet p_172551_) {
		super(p_172550_, p_172551_);
		spearModel = new LivingSpearModel(p_172551_.bakeLayer(LivingSpearModel.living_spear));
	}

	public LivingSpearModel getModel() {
		return spearModel;
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ms,
			MultiBufferSource buffers, int light, int overlay) {

		if (stack.getItem() instanceof LivingSpearItem) {
			Minecraft mc = Minecraft.getInstance();
			LocalPlayer player = mc.player;
			ms.pushPose();
			if (context == ItemDisplayContext.GUI || context == ItemDisplayContext.FIXED
					|| context == ItemDisplayContext.GROUND) {
				frameSpear(ms, context);
			} else {
				applyHeldPose(stack, context, ms, player);
			}

			VertexConsumer baseBuffer = buffers.getBuffer(spearModel.renderType(TEXTURE));
			spearModel.renderToBuffer(ms, baseBuffer, light, OverlayTexture.NO_OVERLAY, -1);
			FormFittingRenderer.render("spear", stack, ms, buffers, light, OverlayTexture.NO_OVERLAY);
			float lux = com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearLuxRules
					.chargeFraction(LivingSpearItem.getLuxCharge(stack));
			if (lux > 0.0F) {
				int color = Math.round(255 * lux) << 24 | 0xFFFFFF;
				VertexConsumer glow = buffers.getBuffer(RenderTypeInit.getLuxGlint());
				spearModel.renderToBuffer(ms, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
			}

			ms.popPose();
		}
	}

	private static void frameSpear(PoseStack pose, ItemDisplayContext context) {
		float scale = context == ItemDisplayContext.GROUND ? 0.18F : 0.23F;
		pose.translate(0.5F, 0.5F, 0.5F);
		pose.mulPose(Axis.ZP.rotationDegrees(-42.0F));
		pose.mulPose(Axis.XP.rotationDegrees(180.0F));
		pose.scale(scale, scale, scale);
		// Centre the 82-pixel spear in the item slot before the diagonal turn.
		pose.translate(1.5F / 16, 36.0F / 16, -7.5F / 16);
	}

	private static void applyHeldPose(ItemStack stack, ItemDisplayContext context, PoseStack ms, LocalPlayer player) {
		ms.mulPose(new Quaternion(Vector3.XP, 180, true).toMoj());
		ms.mulPose(new Quaternion(Vector3.YP, 180, true).toMoj());

		boolean itemIsInUse = player != null && player.getUseItem() == stack && player.getUseItemRemainingTicks() > 0;
		InteractionHand activeHand = player == null ? InteractionHand.MAIN_HAND : player.getUsedItemHand();
		ms.scale(0.65f, 0.65f, 0.65f);
		ms.translate(-0.675, 0, 0.25);
		if (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
				|| context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
			ms.mulPose(new Quaternion(Vector3.XP, 65, true).toMoj());
			ms.translate(0, 0.2, -0.25);
		}

		if (itemIsInUse) {
			if (activeHand == InteractionHand.MAIN_HAND) {
				if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
					ms.mulPose(new Quaternion(Vector3.XP, 180, true).toMoj());
					ms.translate(0, 1, -1);
				}
				if (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) {
					ms.mulPose(new Quaternion(Vector3.XP, -20, true).toMoj());
					ms.translate(-0.55, 0, 0);
				}
			} else {
				if (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
					ms.mulPose(new Quaternion(Vector3.XP, 180, true).toMoj());
					ms.translate(0, -0.55, 0);
				}
				if (context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
					ms.mulPose(new Quaternion(Vector3.XP, -20, true).toMoj());
					ms.translate(0.55, 0, 0);
				}
			}
		}
		// Match the old rear-hand anchor after baking the longer haft in model space.
		ms.translate(0, 6.0F / 16, 0);
	}
}

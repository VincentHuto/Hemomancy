package com.vincenthuto.hemomancy.client.render.item.unstained;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Vector3f;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.item.unstained.UnstainedWarhammerModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class UnstainedWarhammerItemRenderer extends BlockEntityWithoutLevelRenderer {
	private static final ResourceLocation WARHAMMER_TEXTURE =
			Hemomancy.rloc("textures/entity/unstained_weapons/unstained_warhammer.png");
	/** Still-water inlays: the Tear gems and hemolytic channels glow faintly. */
	private static final ResourceLocation WARHAMMER_GLOW =
			Hemomancy.rloc("textures/entity/unstained_weapons/unstained_warhammer_glow.png");
	private static final float GUI_MODEL_SCALE = 0.46F;
	private static final double GUI_MODEL_TRANSLATE_X = 0.42D;
	/** First person, two-handed: the scale that sizes it as the sword-spear in the same carry. */
	private static final float FIRST_PERSON_SCALE = 0.55F;
	/**
	 * Degrees the head turns about the haft in first person, so the bell's wide striking face points down and out toward
	 * what it hits, not up at the sky (the owner's note of 2026-12-05).
	 */
	private static final float FIRST_PERSON_FACE_TURN = 180F;
	/** Model y of the weapon hand's grip (the foot of the wrapped grip). */
	private static final float REAR_GRIP_PX = 15F;
	/** Model y of the free hand's grip (the band below the head). */
	private static final float OFF_HAND_GRIP_PX = 2.5F;
	private static final double GUI_MODEL_TRANSLATE_Y = -0.44D;

	private UnstainedWarhammerModel model;

	public UnstainedWarhammerItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
		super(dispatcher, modelSet);
		if (modelSet != null) {
			this.model = new UnstainedWarhammerModel(modelSet.bakeLayer(UnstainedWarhammerModel.LAYER_LOCATION));
		}
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
			MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		boolean gui = displayContext == ItemDisplayContext.GUI;
		if (gui) {
			Lighting.setupForEntityInInventory();
		}

		poseStack.pushPose();
		applyDisplayTransform(displayContext, poseStack);
		VertexConsumer vertexConsumer = bufferSource.getBuffer(model().renderType(WARHAMMER_TEXTURE));
		model().renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, -1);
		model().renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.eyes(WARHAMMER_GLOW)),
				LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
		poseStack.popPose();

		if (gui) {
			Lighting.setupFor3DItems();
		}
	}

	private UnstainedWarhammerModel model() {
		if (this.model == null) {
			this.model = new UnstainedWarhammerModel(
					Minecraft.getInstance().getEntityModels().bakeLayer(UnstainedWarhammerModel.LAYER_LOCATION));
		}
		return this.model;
	}

	private static void applyDisplayTransform(ItemDisplayContext displayContext, PoseStack poseStack) {
		if (displayContext.firstPerson()) {
			twoHandedFirstPerson(poseStack);
			return;
		}
		poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));

		switch (displayContext) {
			case GUI -> {
				poseStack.translate(GUI_MODEL_TRANSLATE_X, GUI_MODEL_TRANSLATE_Y, 0.0D);
				poseStack.mulPose(Axis.ZP.rotationDegrees(38.0F));
				poseStack.mulPose(Axis.YP.rotationDegrees(36.0F));
				poseStack.scale(GUI_MODEL_SCALE, GUI_MODEL_SCALE, GUI_MODEL_SCALE);
			}
			case GROUND -> {
				poseStack.translate(0.0F, -0.14F, 0.0F);
				poseStack.mulPose(Axis.ZP.rotationDegrees(80.0F));
				poseStack.scale(0.3F, 0.3F, 0.3F);
			}
			case FIXED -> {
				poseStack.translate(0.0F, -0.22F, 0.0F);
				poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));
				poseStack.scale(0.4F, 0.4F, 0.4F);
			}
			case THIRD_PERSON_LEFT_HAND -> applyThirdPersonTransform(poseStack, 1.0F);
			case THIRD_PERSON_RIGHT_HAND -> applyThirdPersonTransform(poseStack, -1.0F);
			default -> {
				poseStack.translate(0.0F, -0.2F, 0.0F);
				poseStack.scale(0.42F, 0.42F, 0.42F);
			}
		}
	}

	/**
	 * Two hands (the owner's ruling of 2026-12-05): the People's Steeple's own first-person frame, held at the foot of the wrapped grip, so the
	 * shared two-handed carry lays the warhammer out across the view as it does the sword-spear. Model up is -y.
	 */
	private static void twoHandedFirstPerson(PoseStack poseStack) {
		poseStack.translate(.5F, .5F, .5F);
		poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
		poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
		poseStack.mulPose(Axis.ZP.rotationDegrees(-18.0F));
		poseStack.scale(FIRST_PERSON_SCALE, FIRST_PERSON_SCALE, FIRST_PERSON_SCALE);
		poseStack.mulPose(Axis.YP.rotationDegrees(FIRST_PERSON_FACE_TURN));
		poseStack.translate(0, -REAR_GRIP_PX / 16F, 0);
	}

	/**
	 * Where the busy off hand closes: the band below the head, ahead of the weapon hand. {@code poses} is the held item's pose as the item
	 * renderer receives it, and is changed.
	 */
	public static Vector3f offHandGrip(PoseStack poses) {
		twoHandedFirstPerson(poses);
		return poses.last().pose().transformPosition(new Vector3f(0, OFF_HAND_GRIP_PX / 16F, 0));
	}

	private static void applyThirdPersonTransform(PoseStack poseStack, float side) {
		poseStack.mulPose(Axis.YP.rotationDegrees(side * 90.0F));
		if(side == -1){
			poseStack.translate(side * 0.48F, -0.5F, -0.5F);
		}else{
			poseStack.mulPose(Axis.YP.rotationDegrees(side * 180.0F));
			poseStack.translate(side * -0.45F, -0.5F, -0.5F);
		}
		poseStack.scale(0.75F, 0.75F, 0.75F);
	}
}

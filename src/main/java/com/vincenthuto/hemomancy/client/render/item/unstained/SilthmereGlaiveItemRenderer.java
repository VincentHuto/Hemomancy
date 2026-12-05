package com.vincenthuto.hemomancy.client.render.item.unstained;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Vector3f;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.item.unstained.SilthmereGlaiveModel;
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

public class SilthmereGlaiveItemRenderer extends BlockEntityWithoutLevelRenderer {
	private static final ResourceLocation GLAIVE_TEXTURE =
			Hemomancy.rloc("textures/entity/unstained_weapons/silthmere_glaive.png");
	/** Still-water inlays: the Tear gems and hemolytic channels glow faintly. */
	private static final ResourceLocation GLAIVE_GLOW =
			Hemomancy.rloc("textures/entity/unstained_weapons/silthmere_glaive_glow.png");
	private static final float GUI_MODEL_SCALE = 0.32F;
	private static final double GUI_MODEL_TRANSLATE_X = 0.42D;
	/** First person, two-handed: the scale that sizes it as the sword-spear in the same carry. */
	private static final float FIRST_PERSON_SCALE = 0.38F;
	/** Model y of the weapon hand's grip (the band above the butt cap). */
	private static final float REAR_GRIP_PX = 17F;
	/** Model y of the free hand's grip (the band a hand above it). */
	private static final float OFF_HAND_GRIP_PX = 11.5F;
	private static final double GUI_MODEL_TRANSLATE_Y = -0.4D;

	private SilthmereGlaiveModel model;

	public SilthmereGlaiveItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
		super(dispatcher, modelSet);
		if (modelSet != null) {
			this.model = new SilthmereGlaiveModel(modelSet.bakeLayer(SilthmereGlaiveModel.LAYER_LOCATION));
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
		VertexConsumer vertexConsumer = bufferSource.getBuffer(model().renderType(GLAIVE_TEXTURE));
		model().renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, -1);
		model().renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.eyes(GLAIVE_GLOW)),
				LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
		poseStack.popPose();

		if (gui) {
			Lighting.setupFor3DItems();
		}
	}

	private SilthmereGlaiveModel model() {
		if (this.model == null) {
			this.model = new SilthmereGlaiveModel(
					Minecraft.getInstance().getEntityModels().bakeLayer(SilthmereGlaiveModel.LAYER_LOCATION));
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
				poseStack.mulPose(Axis.ZP.rotationDegrees(43.0F));
				poseStack.mulPose(Axis.YP.rotationDegrees(34.0F));
				poseStack.scale(GUI_MODEL_SCALE, GUI_MODEL_SCALE, GUI_MODEL_SCALE);
			}
			case GROUND -> {
				poseStack.translate(0.0F, -0.12F, 0.0F);
				poseStack.mulPose(Axis.ZP.rotationDegrees(78.0F));
				poseStack.scale(0.26F, 0.26F, 0.26F);
			}
			case FIXED -> {
				poseStack.translate(0.0F, -0.18F, 0.0F);
				poseStack.mulPose(Axis.ZP.rotationDegrees(45.0F));
				poseStack.scale(0.34F, 0.34F, 0.34F);
			}
			case THIRD_PERSON_LEFT_HAND -> applyThirdPersonTransform(poseStack, 1.0F);
			case THIRD_PERSON_RIGHT_HAND -> applyThirdPersonTransform(poseStack, -1.0F);
			default -> {
				poseStack.translate(0.0F, -0.18F, 0.0F);
				poseStack.scale(0.36F, 0.36F, 0.36F);
			}
		}
	}

	/**
	 * Two hands (the owner's ruling of 2026-12-05): the People's Steeple's own first-person frame, held at the band above the butt cap, so the
	 * shared two-handed carry lays the glaive out across the view as it does the sword-spear. Model up is -y.
	 */
	private static void twoHandedFirstPerson(PoseStack poseStack) {
		poseStack.translate(.5F, .5F, .5F);
		poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
		poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
		poseStack.mulPose(Axis.ZP.rotationDegrees(-18.0F));
		poseStack.scale(FIRST_PERSON_SCALE, FIRST_PERSON_SCALE, FIRST_PERSON_SCALE);
		poseStack.translate(0, -REAR_GRIP_PX / 16F, 0);
	}

	/**
	 * Where the busy off hand closes: the band a hand above it, ahead of the weapon hand. {@code poses} is the held item's pose as the item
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
			poseStack.translate(side * -0.48F, -0.5F, -0.5F);
		}
		poseStack.scale(0.75F, 0.75F, 0.75F);
	}
}

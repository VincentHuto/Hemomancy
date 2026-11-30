package com.vincenthuto.hemomancy.client.model.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.util.Lazy;

/** Hooded respirator and plate with animated cape and tabards. */
public class UnstainedArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

	public static final ModelLayerLocation UNSTAINED_HELMET_LAYER = new ModelLayerLocation(
			Hemomancy.rloc("unstained_helmet"), "main");
	public static final ModelLayerLocation UNSTAINED_CHEST_LAYER = new ModelLayerLocation(
			Hemomancy.rloc("unstained_chest"), "main");
	public static final ModelLayerLocation UNSTAINED_LEGS_LAYER = new ModelLayerLocation(
			Hemomancy.rloc("unstained_leggings"), "main");
	public static final ModelLayerLocation UNSTAINED_FEET_LAYER = new ModelLayerLocation(
			Hemomancy.rloc("unstained_boots"), "main");

	public static final Lazy<UnstainedArmorModel<LivingEntity>> helmet = Lazy.of(() -> new UnstainedArmorModel<>(
			Minecraft.getInstance().getEntityModels().bakeLayer(UNSTAINED_HELMET_LAYER)));
	public static final Lazy<UnstainedArmorModel<LivingEntity>> chest = Lazy.of(() -> new UnstainedArmorModel<>(
			Minecraft.getInstance().getEntityModels().bakeLayer(UNSTAINED_CHEST_LAYER)));
	public static final Lazy<UnstainedArmorModel<LivingEntity>> legs = Lazy.of(
			() -> new UnstainedArmorModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(UNSTAINED_LEGS_LAYER)));
	public static final Lazy<UnstainedArmorModel<LivingEntity>> boots = Lazy.of(
			() -> new UnstainedArmorModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(UNSTAINED_FEET_LAYER)));

	// Present only in the chest or leggings layer; null elsewhere.
	private final ModelPart cape;
	private final ModelPart frontTabard;
	private final ModelPart backTabard;

	public UnstainedArmorModel(ModelPart root) {
		super(root, RenderType::entityTranslucent);
		this.cape = this.body.hasChild("cape") ? this.body.getChild("cape") : null;
		this.frontTabard = this.body.hasChild("front_tabard") ? this.body.getChild("front_tabard") : null;
		this.backTabard = this.body.hasChild("back_tabard") ? this.body.getChild("back_tabard") : null;
	}

	public static LayerDefinition createHeadLayer(EquipmentSlot slot) {
		return UnstainedArmorMesh.helm();
	}

	public static LayerDefinition createBodyLayer(EquipmentSlot slot) {
		return switch (slot) {
			case LEGS -> UnstainedArmorMesh.leggings();
			case FEET -> UnstainedArmorMesh.boots();
			default -> UnstainedArmorMesh.chestplate();
		};
	}

	public boolean hasFaceShield() {
		return this.head.hasChild("main_face_shield");
	}

	/**
	 * The cape lifts behind a striding wearer and the tabards swing clear of the legs. Called after the wearer's pose
	 * has been copied onto the standard parts.
	 */
	public void animateRobes(float limbSwingAmount, float ageInTicks) {
		float stride = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
		float breath = Mth.sin(ageInTicks * 0.07F) * 0.02F;
		if (this.cape != null) {
			this.cape.xRot = this.cape.getInitialPose().xRot + stride * 0.45F + breath;
		}
		if (this.frontTabard != null) {
			this.frontTabard.xRot = this.frontTabard.getInitialPose().xRot
					+ Math.min(Math.min(this.leftLeg.xRot, this.rightLeg.xRot), 0.0F) * 0.9F;
			this.backTabard.xRot = this.backTabard.getInitialPose().xRot
					+ Math.max(Math.max(this.leftLeg.xRot, this.rightLeg.xRot), 0.0F) * 0.9F
					+ stride * 0.1F;
		}
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
			int packedColor) {
		this.hat.visible = false;
		renderPart(this.head, poseStack, buffer, packedLight, packedOverlay, packedColor);
		renderPart(this.body, poseStack, buffer, packedLight, packedOverlay, packedColor);
		renderPart(this.rightArm, poseStack, buffer, packedLight, packedOverlay, packedColor);
		renderPart(this.leftArm, poseStack, buffer, packedLight, packedOverlay, packedColor);
		renderPart(this.rightLeg, poseStack, buffer, packedLight, packedOverlay, packedColor);
		renderPart(this.leftLeg, poseStack, buffer, packedLight, packedOverlay, packedColor);
	}

	private static void renderPart(ModelPart part, PoseStack poseStack, VertexConsumer buffer, int packedLight,
			int packedOverlay, int packedColor) {
		if (part.visible) {
			part.render(poseStack, buffer, packedLight, packedOverlay, packedColor);
		}
	}
}

package com.vincenthuto.hemomancy.client.model.entity.boss.endgame;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperTheCrownedRefusalEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public class VesperTheCrownedRefusalModel extends HierarchicalModel<VesperTheCrownedRefusalEntity> {
	private final ModelPart modelRoot = VesperRiderMesh.createRoot();
	private final ModelPart whole = modelRoot.getChild("whole");
	private final ModelPart vesper = whole.getChild("vesper");
	private final ModelPart head2 = vesper.getChild("head2");
	private final ModelPart body = vesper.getChild("body");
	private final ModelPart ClothBack = body.getChild("ClothBack");
	private final ModelPart ClothBack1 = ClothBack.getChild("ClothBack1");
	private final ModelPart ClothBack2 = ClothBack1.getChild("ClothBack2");
	private final ModelPart ClothBackR2 = ClothBack2.getChild("ClothBackR2");
	private final ModelPart ClothBackL2 = ClothBack2.getChild("ClothBackL2");
	private final ModelPart leftArm = vesper.getChild("leftArm");
	private final ModelPart lShoulder = leftArm.getChild("lShoulder");
	private final ModelPart lElbow = lShoulder.getChild("lElbow");
	private final ModelPart leftGrip = lElbow.getChild("leftGrip");
	private final ModelPart rightArm = vesper.getChild("rightArm");
	private final ModelPart rShoulder = rightArm.getChild("rShoulder");
	private final ModelPart rElbow = rShoulder.getChild("rElbow");
	private final ModelPart rightGrip = rElbow.getChild("rightGrip");

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight,
			int packedOverlay, int packedColor) {
		renderVesperOnly(poseStack, vertexConsumer, packedLight, packedOverlay, packedColor);
	}

	public void translateToRiderWeapon(PoseStack poseStack) {
		whole.translateAndRotate(poseStack);
		vesper.translateAndRotate(poseStack);
		rightArm.translateAndRotate(poseStack);
		rShoulder.translateAndRotate(poseStack);
		rElbow.translateAndRotate(poseStack);
		rightGrip.translateAndRotate(poseStack);
	}

	public void translateToRiderLeftHand(PoseStack poseStack) {
		whole.translateAndRotate(poseStack);
		vesper.translateAndRotate(poseStack);
		leftArm.translateAndRotate(poseStack);
		lShoulder.translateAndRotate(poseStack);
		lElbow.translateAndRotate(poseStack);
		leftGrip.translateAndRotate(poseStack);
	}

	/** Vesper alone; the mount he rides is the separately generated {@link VesperMountModel}. */
	public void renderVesperOnly(PoseStack poseStack, VertexConsumer vertexConsumer,
			int packedLight, int packedOverlay, int packedColor) {
		poseStack.pushPose();
		whole.translateAndRotate(poseStack);
		vesper.render(poseStack, vertexConsumer, packedLight, packedOverlay, packedColor);
		poseStack.popPose();
	}

	@Override
	public void setupAnim(VesperTheCrownedRefusalEntity entity, float limbSwing, float limbSwingAmount,
			float ageInTicks, float netHeadYaw, float headPitch) {
		whole.getAllParts().forEach(ModelPart::resetPose);
		if (entity.getTransitionTick() > 0) {
			this.animate(entity.transformationAnimationState,
					VesperTheCrownedRefusalAnimations.TRANSFORMATION, ageInTicks);
			return;
		}
		// The mount model has already advanced this entity's motion state this frame; ride the same clocks.
		VesperMountAnimState motion = VesperMountAnimState.of(entity);
		VesperRiderMotion.State state = new VesperRiderMotion.State(entity.getAttack(),
				motion.attackTime(), motion.staggerTime(),
				entity.getActiveAnchor() >= 0, entity.getFlightMode(), entity.isBurrowing());
		seated(ageInTicks);
		neckGripTuck(motion.riderGrip());
		crossbarRaise(VesperRiderMotion.weight(VesperRiderMotion.Pose.CROSSBAR_RAISE, state), ageInTicks);
		woundRecoil(motion.riderRecoil(), ageInTicks);
		flightLean(motion.riderFlight(), motion.bank(), motion.flightPitch());
		stagger(VesperRiderMotion.weight(VesperRiderMotion.Pose.STAGGER, state), ageInTicks);
		if (entity.getActiveAnchor() < 0 && !entity.isBurrowing()) {
			this.head2.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;
			this.head2.yRot += Mth.wrapDegrees(netHeadYaw) * Mth.DEG_TO_RAD * 0.5F;
		}
	}

	// Rider poses, each added on top of the Blockbench rest pose and scaled by its weight.

	private void seated(float age) {
		float breath = Mth.sin(age * 0.07F);
		this.body.xRot += breath * 0.02F;
		this.head2.xRot -= breath * 0.015F;
		this.rightArm.xRot += Mth.sin(age * 0.05F) * 0.03F;
		this.leftArm.xRot += Mth.sin(age * 0.05F + 1.1F) * 0.03F;
		this.ClothBack.xRot += Mth.sin(age * 0.24F) * 0.035F;
		this.ClothBack1.xRot += Mth.sin(age * 0.31F) * 0.055F;
		this.ClothBack2.xRot += Mth.sin(age * 0.39F) * 0.075F;
		this.ClothBackR2.xRot += Mth.sin(age * 0.43F) * 0.06F;
		this.ClothBackL2.xRot += Mth.sin(age * 0.43F + Mth.PI) * 0.06F;
	}

	/** He leans forward, tucks low and takes the mount's nape in his free (left) hand. */
	private void neckGripTuck(float w) {
		if (w <= 0.0F) return;
		this.vesper.xRot += 0.55F * w;
		this.vesper.y += 4.0F * w;
		this.vesper.z -= 5.0F * w;
		this.head2.xRot -= 0.35F * w;
		this.leftArm.xRot -= 1.35F * w;
		this.leftArm.zRot += 0.15F * w;
		this.lElbow.xRot -= 0.4F * w;
		this.rightArm.xRot -= 0.45F * w;
		this.rightArm.zRot -= 0.35F * w;
		this.ClothBack.xRot -= 0.5F * w;
		this.ClothBack1.xRot -= 0.35F * w;
	}

	private void crossbarRaise(float w, float age) {
		if (w <= 0.0F) return;
		this.leftArm.xRot -= 2.4F * w;
		this.leftArm.zRot -= 0.25F * w;
		this.lElbow.xRot += 0.35F * w;
		this.leftArm.yRot += Mth.sin(age * 0.35F) * 0.08F * w;
		this.body.yRot += 0.15F * w;
		this.head2.xRot -= 0.25F * w;
	}

	private void woundRecoil(float w, float age) {
		if (w <= 0.0F) return;
		float tremor = Mth.sin(age * 1.9F) * 0.03F;
		this.vesper.xRot -= 0.22F * w;
		this.body.xRot -= 0.12F * w + tremor * w;
		this.rightArm.zRot -= 0.45F * w;
		this.leftArm.zRot += 0.45F * w;
		this.head2.xRot += 0.3F * w;
	}

	private void flightLean(float w, float bank, float pitch) {
		if (w <= 0.0F) return;
		this.vesper.xRot += (0.25F - pitch * 0.01F) * w;
		this.vesper.zRot -= bank * Mth.DEG_TO_RAD * 0.35F * w;
		this.ClothBack.xRot -= 0.7F * w;
		this.ClothBack1.xRot -= 0.45F * w;
		this.ClothBack2.xRot -= 0.3F * w;
	}

	private void stagger(float w, float age) {
		if (w <= 0.0F) return;
		this.vesper.xRot += 0.35F * w;
		this.vesper.zRot += Mth.sin(age * 0.8F) * 0.12F * w;
		this.head2.xRot += 0.4F * w;
		this.rightArm.xRot += 0.4F * w;
	}

	@Override
	public ModelPart root() {
		return modelRoot;
	}
}

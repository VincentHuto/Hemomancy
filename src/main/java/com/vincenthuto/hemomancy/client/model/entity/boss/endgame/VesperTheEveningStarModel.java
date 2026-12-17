package com.vincenthuto.hemomancy.client.model.entity.boss.endgame;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.*;
import com.vincenthuto.hutoslib.client.HLClientUtils;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public class VesperTheEveningStarModel extends HierarchicalModel<VesperTheEveningStarEntity> {
	private final ModelPart modelRoot = VesperEveningStarMesh.createRoot();
	private final ModelPart whole = modelRoot.getChild("whole");
	private final ModelPart body = whole.getChild("body");
	private final ModelPart head = body.getChild("head");
	private final ModelPart crown = head.getChild("crown");
	private final ModelPart hood = head.getChild("hood");
	private final ModelPart face = head.getChild("face");
	private final ModelPart burningCrown = crown.getChild("burning_crown");
	private final ModelPart bloodMist = burningCrown.getChild("blood_mist");
	private final ModelPart flammeusFlames = burningCrown.getChild("flammeus_flames");
	private final ModelPart risingEmbers = burningCrown.getChild("rising_embers");
	private final ModelPart ClothBack = body.getChild("ClothBack");
	private final ModelPart ClothBack1 = ClothBack.getChild("ClothBack1");
	private final ModelPart ClothBack2 = ClothBack1.getChild("ClothBack2");
	private final ModelPart ClothBackR2 = ClothBack2.getChild("ClothBackR2");
	private final ModelPart ClothBackL2 = ClothBack2.getChild("ClothBackL2");
	private final ModelPart ClothBackL3 = ClothBackL2.getChild("ClothBackL3");
	private final ModelPart SideclothL1 = body.getChild("SideclothL1");
	private final ModelPart SideclothL5 = body.getChild("SideclothL5");
	private final ModelPart rightArm = body.getChild("rightArm");
	private final ModelPart rShoulder = rightArm.getChild("rShoulder");
	private final ModelPart rElbow = rShoulder.getChild("rElbow");
	private final ModelPart rightGrip = rElbow.getChild("rightGrip");
	private final ModelPart leftArm = body.getChild("leftArm");
	private final ModelPart lShoulder = leftArm.getChild("rShoulder2");
	private final ModelPart lElbow = lShoulder.getChild("rElbow2");
	private final ModelPart leftGrip = lElbow.getChild("leftGrip");
	private final ModelPart leftLeg = whole.getChild("leftLeg");
	private final ModelPart leftLeg2 = leftLeg.getChild("leftLeg2");
	private final ModelPart leftBoot = leftLeg2.getChild("leftBoot");
	private final ModelPart rightLeg = whole.getChild("rightLeg");
	private final ModelPart rightLeg2 = rightLeg.getChild("rightLeg2");
	private final ModelPart rightBoot = rightLeg2.getChild("rightBoot");
	private final Vector3f animationVectorCache = new Vector3f();
	private final float[] soleCache = new float[2];
	private final float[] floorCache = new float[2];
	private final java.util.List<ModelPart> parts = whole.getAllParts().toList();
	private final VesperEveningStarMoves.Rig rig = new VesperEveningStarMoves.Rig(whole, body, head,
			rightArm, rElbow, leftArm, lElbow, rightLeg, rightLeg2, leftLeg, leftLeg2);

	public VesperTheEveningStarModel() {
		burningCrown.visible = false;
	}

	public void translateToWeapon(PoseStack poseStack) {
		whole.translateAndRotate(poseStack);
		body.translateAndRotate(poseStack);
		rightArm.translateAndRotate(poseStack);
		rShoulder.translateAndRotate(poseStack);
		rElbow.translateAndRotate(poseStack);
		rightGrip.translateAndRotate(poseStack);
	}

	public void translateToLeftWeapon(PoseStack poseStack) {
		whole.translateAndRotate(poseStack);
		body.translateAndRotate(poseStack);
		leftArm.translateAndRotate(poseStack);
		lShoulder.translateAndRotate(poseStack);
		lElbow.translateAndRotate(poseStack);
		leftGrip.translateAndRotate(poseStack);
	}

	public void renderBurningCrown(PoseStack poseStack, MultiBufferSource buffer, RenderType mistType,
			RenderType fireType, int packedLight, int packedOverlay) {
		poseStack.pushPose();
		whole.translateAndRotate(poseStack);
		body.translateAndRotate(poseStack);
		head.translateAndRotate(poseStack);
		crown.translateAndRotate(poseStack);
		burningCrown.translateAndRotate(poseStack);
		VertexConsumer fire = buffer.getBuffer(fireType);
		flammeusFlames.render(poseStack, fire, LightTexture.FULL_BRIGHT, packedOverlay);
		risingEmbers.render(poseStack, fire, LightTexture.FULL_BRIGHT, packedOverlay);
		bloodMist.render(poseStack, buffer.getBuffer(mistType), packedLight, packedOverlay);
		poseStack.popPose();
	}

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay,
                               int packedColor) {
        whole.render(poseStack, vertexConsumer, packedLight, packedOverlay, packedColor);
    }

    @Override
    public void setupAnim(VesperTheEveningStarEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
		float partialTick = HLClientUtils.getPartialTicks();
		float frame = AnimationTime.age(entity, partialTick);
		VesperEveningStarAnimState state = VesperEveningStarAnimState.of(entity);
		state.update(entity, partialTick);
		resetCombatPose();
		this.hood.visible = VesperEveningStarPresentationRules.isHoodVisible(
				entity.isHoodRemoved(), entity.getHoodRemovalTick());
		this.face.visible = entity.isHoodRemoved();

		if (entity.isAwaitingAbsorption()) {
			applyAuthoredAnimation(VesperTheEveningStarAnimations.DEFEAT,
					state.downedTime());
			finishPose(entity, state, frame);
			return;
		}
		if (entity.isHoodRemovalActive()) {
			applyAuthoredAnimation(VesperTheEveningStarAnimations.IDLE, frame);
			applyAuthoredAnimation(VesperTheEveningStarAnimations.REMOVE_HOOD,
					state.hoodTime());
			applyHeadTracking(netHeadYaw, headPitch);
			finishPose(entity, state, frame);
			return;
		}

		// The guard his weapon is carried in, then whatever move is under way keyed over it on the move's own clock.
		VesperWeaponAction action = entity.getWeaponAction();
		float[] pose = VesperEveningStarMoves.stance(entity.getActiveTemper(), entity.isRaging(), frame,
				state.stanceTime());
		VesperEveningStarMoves.act(action, entity.getActionVariant(), state.actionTime(), pose);
		VesperEveningStarMoves.apply(this.rig, pose);
		applyGait(state, action == VesperWeaponAction.NONE);
		applySecondaryClothMotion(frame);
		if (entity.hurtTime > 0) {
			float hitTick = Math.max(0.0F, entity.hurtDuration - entity.hurtTime + partialTick);
			applyAuthoredAnimation(VesperTheEveningStarAnimations.HIT, hitTick);
		}
		applyHeadTracking(netHeadYaw, headPitch);
		finishPose(entity, state, frame);
    }

	/** Eases the pose out of the last frame, then sets the boots on the ground. */
	private void finishPose(VesperTheEveningStarEntity entity, VesperEveningStarAnimState state, float frame) {
		state.blend(this.parts);
		plantFeet(entity, state);
		if (VesperEveningStarPresentationRules.shouldRenderBurningCrown(entity.isHoodRemoved(),
				entity.getHoodRemovalTick(), entity.isAwaitingAbsorption())) {
			applyAuthoredAnimation(VesperBurningCrownAnimation.LOOP, frame);
		}
	}

	/**
	 * Walks the legs by the distance actually travelled, in the direction actually travelled: forward and back swing
	 * the thighs, a strafe swings them out to the side, and the knee lifts through each swing. The stance's set feet
	 * give way to the stride as he speeds up. The body height is not bobbed here; {@link #plantFeet} finds it from
	 * whichever boot is down.
	 */
	private void applyGait(VesperEveningStarAnimState state, boolean armsFree) {
		float stride = state.stride();
		if (stride < 0.002F) return;
		float settle = 1.0F - 0.75F * stride;
		this.rightLeg.xRot *= settle;
		this.leftLeg.xRot *= settle;
		this.rightLeg.yRot *= settle;
		this.leftLeg.yRot *= settle;
		this.rightLeg2.xRot *= settle;
		this.leftLeg2.xRot *= settle;
		float swing = VesperEveningStarPose.STEP_SWING * stride;
		float ahead = state.driveForward();
		float side = state.driveLateral();
		float phase = state.gaitPhase();
		stepLeg(this.rightLeg, this.rightLeg2, phase, swing, stride, ahead, side);
		stepLeg(this.leftLeg, this.leftLeg2, phase + 0.5F, swing, stride, ahead, side);
		float sway = VesperEveningStarPose.legSwing(phase);
		this.body.xRot += 0.09F * stride * ahead;
		this.body.zRot += 0.06F * stride * side;
		this.body.yRot += 0.07F * stride * sway * ahead;
		if (armsFree) {
			this.rightArm.xRot += 0.12F * stride * sway * ahead;
			this.leftArm.xRot -= 0.12F * stride * sway * ahead;
		}
		this.ClothBack.xRot += 0.3F * stride * ahead;
		this.ClothBack2.xRot += 0.18F * stride * Math.abs(ahead) + 0.08F * stride * sway;
		this.ClothBack1.xRot += 0.22F * stride * ahead;
		this.ClothBack2.xRot += 0.12F * stride * Math.abs(ahead);
	}

	private static void stepLeg(ModelPart thigh, ModelPart shin, float phase, float swing, float stride,
			float ahead, float side) {
		float reach = VesperEveningStarPose.legSwing(phase);
		float lift = VesperEveningStarPose.legLift(phase) * stride;
		thigh.xRot += -swing * reach * ahead - lift * 0.32F;
		thigh.zRot += -swing * reach * side * 0.75F;
		shin.xRot += lift * 0.95F;
	}

	/**
	 * Sets the body on its boots: the hips settle until the lowest boot meets the floor under it, sink a little into
	 * uneven ground so the lower boot can reach, and any leg that would push into a step folds at the knee instead.
	 * Planted boots lie flat on the ground they stand on.
	 */
	private void plantFeet(VesperTheEveningStarEntity entity, VesperEveningStarAnimState state) {
		float unitsPerBlock = 16.0F / VesperEveningStarAnimState.renderScale(entity);
		ModelPart[] thighs = { this.leftLeg, this.rightLeg };
		ModelPart[] shins = { this.leftLeg2, this.rightLeg2 };
		ModelPart[] boots = { this.leftBoot, this.rightBoot };
		for (int i = 0; i < 2; i++) {
			ModelPart thigh = thighs[i];
			ModelPart shin = shins[i];
			soleCache[i] = this.whole.y + thigh.y + VesperEveningStarPose.soleDrop(thigh.xRot, shin.xRot, thigh.zRot);
			floorCache[i] = VesperEveningStarPose.FLOOR_Y - state.groundUnder(i) * unitsPerBlock;
			state.setFoot(i, this.whole.x + thigh.x + shin.x,
					this.whole.z + thigh.z + VesperEveningStarPose.soleReach(thigh.xRot, shin.xRot));
		}
		float weight = state.groundWeight();
		if (weight <= 0.001F) return;
		float shift = VesperEveningStarPose.bodyShift(soleCache, floorCache) * weight;
		this.whole.y += shift;
		for (int i = 0; i < 2; i++) {
			ModelPart thigh = thighs[i];
			ModelPart shin = shins[i];
			float fold = VesperEveningStarPose.foldFor(thigh.xRot, shin.xRot, thigh.zRot,
					soleCache[i] + shift - floorCache[i]) * weight;
			thigh.xRot -= fold;
			shin.xRot += 2.0F * fold;
			float sole = this.whole.y + thigh.y + VesperEveningStarPose.soleDrop(thigh.xRot, shin.xRot, thigh.zRot);
			float contact = 1.0F - Mth.clamp((floorCache[i] - sole) / 3.0F, 0.0F, 1.0F);
			boots[i].xRot = Mth.lerp(contact * weight * 0.85F, boots[i].xRot, -(thigh.xRot + shin.xRot));
		}
	}

	/**
	 * The cloth hangs from a torso that leans and twists, so it swings back toward plumb against the torso's lean,
	 * then sways a little on its own.
	 */
	private void applySecondaryClothMotion(float frame) {
		float lean = this.body.xRot;
		this.ClothBack.xRot -= lean * 0.75F;
		this.ClothBack1.xRot -= lean * 0.6F;
		this.ClothBack2.xRot += lean * 0.15F;
		this.SideclothL1.zRot -= this.body.zRot * 0.6F;
		this.SideclothL5.zRot -= this.body.zRot * 0.6F;
        this.ClothBack.xRot += Mth.sin(frame * 0.3F) * 0.05F;
        this.ClothBack1.xRot += Mth.sin(frame * 0.5F) * 0.08F;
        this.ClothBack2.xRot += Mth.sin(frame * 0.7F) * 0.12F;
        this.ClothBackR2.xRot += Mth.sin(frame * 0.75F) * 0.10F;
        this.ClothBackL2.xRot += Mth.sin(frame * 0.75F + Mth.PI) * 0.10F;
        this.ClothBackL3.xRot += Mth.sin(frame * 0.8F) * 0.16F;
	}

	/** The head keeps on its mark whatever the torso is doing under it. */
	private void applyHeadTracking(float netHeadYaw, float headPitch) {
		this.head.yRot += Mth.wrapDegrees(netHeadYaw) * Mth.DEG_TO_RAD * 0.85F - this.body.yRot;
		this.head.xRot += headPitch * Mth.DEG_TO_RAD * 0.75F - this.body.xRot * 0.8F;
		this.head.zRot -= this.body.zRot * 0.6F;
	}

	@Override
	public ModelPart root() {
		return modelRoot;
	}

	private void applyAuthoredAnimation(AnimationDefinition animation, float ticks) {
		KeyframeAnimations.animate(this, animation, (long) (ticks * 50.0F), 1.0F, animationVectorCache);
	}

	private void resetCombatPose() {
		this.parts.forEach(ModelPart::resetPose);
	}

}

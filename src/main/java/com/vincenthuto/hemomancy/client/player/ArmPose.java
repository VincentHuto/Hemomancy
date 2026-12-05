package com.vincenthuto.hemomancy.client.player;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/**
 * One frame of a held weapon's third-person pose: the swinging arm, the torso's twist, the free arm, and how much of it
 * to blend over the model's own pose ({@code weight}). Every weapon-art move and the remaining Living strokes are drawn
 * through it (it came out of the Unstained weapons' old stroke table, deleted with weapon arts stage 3, 2026-12-04).
 */
public record ArmPose(float armXRot, float armYRot, float armZRot, float bodyYRot, float weight,
		float offXRot, float offYRot, float offZRot) {
	/**
	 * Poses the swinging arm, torso and free arm. The free arm follows fully only when its hand is empty; a held shield or
	 * tool keeps most of its own pose.
	 */
	public static void apply(HumanoidModel<?> model, ArmPose pose, boolean rightHanded, boolean offhandFree) {
		var arm = rightHanded ? model.rightArm : model.leftArm;
		var offArm = rightHanded ? model.leftArm : model.rightArm;
		arm.xRot = Mth.lerp(pose.weight, arm.xRot, pose.armXRot);
		arm.yRot = Mth.lerp(pose.weight, arm.yRot, pose.armYRot);
		arm.zRot = Mth.lerp(pose.weight, arm.zRot, pose.armZRot);
		float offWeight = pose.weight * (offhandFree ? 1.0F : .35F);
		offArm.xRot = Mth.lerp(offWeight, offArm.xRot, pose.offXRot);
		offArm.yRot = Mth.lerp(offWeight, offArm.yRot, pose.offYRot);
		offArm.zRot = Mth.lerp(offWeight, offArm.zRot, pose.offZRot);
		model.body.yRot = Mth.lerp(pose.weight, model.body.yRot, pose.bodyYRot);
		model.rightArm.x = -Mth.cos(model.body.yRot) * 5.0F;
		model.rightArm.z = Mth.sin(model.body.yRot) * 5.0F;
		model.leftArm.x = Mth.cos(model.body.yRot) * 5.0F;
		model.leftArm.z = -Mth.sin(model.body.yRot) * 5.0F;
	}
}

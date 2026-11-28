package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftVisualRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * The third-person body of the Updraft, Flammeus's school movement (blood moveset, stage 3). On the jet the arms sweep
 * back and out and the legs hang straight together over the flame; on the hang the arms spread wide and the knees come
 * up, the body crouched on the heat; on the plunge the arms go up overhead and the legs drive straight down for the slam.
 * Read from the live {@code UPDRAFT_LAUNCH} and {@code UPDRAFT_HANG} cues, so every viewer sees the move as it is drawn.
 * Claims the frame while one of them answers.
 */
final class UpdraftPlayerPose {
	/** The jet's pose holds this many ticks past the jet's end, then gives the body back. */
	private static final int JET_HOLD = 2;
	/** Every pose eases in over this many ticks. */
	private static final float EASE = 2.0F;

	private UpdraftPlayerPose() {
	}

	static boolean apply(Player player, HumanoidModel<?> model, float partial) {
		double time = AnimationTime.gameTime(player.level(), (double) partial);
		int id = player.getId();
		ManipulationVisualPacket hang = ManipulationVisualRenderer.liveCue(id, ManipulationVisuals.Form.UPDRAFT_HANG);
		if (hang != null) {
			float age = ManipulationVisualRenderer.liveCueAge(id, ManipulationVisuals.Form.UPDRAFT_HANG, time);
			float in = (float) HemoEasing.smoothstep(Math.min(1.0F, Math.max(0.0F, age) / EASE));
			if (UpdraftVisualRules.plunging(hang.count())) plunge(model, in);
			else hang(model, in, (float) UpdraftVisualRules.shudder(Math.max(0.0F, age)));
			copy(model);
			return true;
		}
		ManipulationVisualPacket launch = ManipulationVisualRenderer.liveCue(id, ManipulationVisuals.Form.UPDRAFT_LAUNCH);
		if (launch == null) return false;
		float age = ManipulationVisualRenderer.liveCueAge(id, ManipulationVisuals.Form.UPDRAFT_LAUNCH, time);
		int jet = UpdraftVisualRules.launchForm(launch.count()).jetTicks;
		if (age < 0 || age > jet + JET_HOLD) return false;
		float in = (float) HemoEasing.smoothstep(Math.min(1.0F, age / EASE));
		float out = 1.0F - (float) HemoEasing.smoothstep(Math.max(0.0F, (age - jet) / JET_HOLD));
		jet(model, in * out);
		copy(model);
		return true;
	}

	/** Riding the jet: arms swept back and out, legs straight and together, toes down. */
	private static void jet(HumanoidModel<?> model, float weight) {
		model.rightArm.xRot = Mth.lerp(weight, model.rightArm.xRot, 0.6F);
		model.leftArm.xRot = Mth.lerp(weight, model.leftArm.xRot, 0.6F);
		model.rightArm.zRot = Mth.lerp(weight, model.rightArm.zRot, 0.55F);
		model.leftArm.zRot = Mth.lerp(weight, model.leftArm.zRot, -0.55F);
		model.rightLeg.xRot = Mth.lerp(weight, model.rightLeg.xRot, 0.12F);
		model.leftLeg.xRot = Mth.lerp(weight, model.leftLeg.xRot, 0.04F);
		model.rightLeg.zRot = Mth.lerp(weight, model.rightLeg.zRot, 0.02F);
		model.leftLeg.zRot = Mth.lerp(weight, model.leftLeg.zRot, -0.02F);
	}

	/** Hanging on the heat: arms spread wide, knees up, jolted on each pulse. */
	private static void hang(HumanoidModel<?> model, float weight, float shudder) {
		float jolt = shudder * 0.12F;
		model.rightArm.xRot = Mth.lerp(weight, model.rightArm.xRot, -0.2F);
		model.leftArm.xRot = Mth.lerp(weight, model.leftArm.xRot, -0.2F);
		model.rightArm.zRot = Mth.lerp(weight, model.rightArm.zRot, 1.2F + jolt);
		model.leftArm.zRot = Mth.lerp(weight, model.leftArm.zRot, -1.2F - jolt);
		model.rightLeg.xRot = Mth.lerp(weight, model.rightLeg.xRot, -0.75F + jolt);
		model.leftLeg.xRot = Mth.lerp(weight, model.leftLeg.xRot, -0.4F + jolt);
		model.rightLeg.zRot = Mth.lerp(weight, model.rightLeg.zRot, 0.12F);
		model.leftLeg.zRot = Mth.lerp(weight, model.leftLeg.zRot, -0.12F);
	}

	/** The plunge: arms up overhead, legs driven straight down together. */
	private static void plunge(HumanoidModel<?> model, float weight) {
		model.rightArm.xRot = Mth.lerp(weight, model.rightArm.xRot, -2.8F);
		model.leftArm.xRot = Mth.lerp(weight, model.leftArm.xRot, -2.8F);
		model.rightArm.zRot = Mth.lerp(weight, model.rightArm.zRot, 0.25F);
		model.leftArm.zRot = Mth.lerp(weight, model.leftArm.zRot, -0.25F);
		model.rightLeg.xRot = Mth.lerp(weight, model.rightLeg.xRot, 0.05F);
		model.leftLeg.xRot = Mth.lerp(weight, model.leftLeg.xRot, 0.05F);
		model.rightLeg.zRot = Mth.lerp(weight, model.rightLeg.zRot, 0.03F);
		model.leftLeg.zRot = Mth.lerp(weight, model.leftLeg.zRot, -0.03F);
	}

	private static void copy(HumanoidModel<?> model) {
		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
			playerModel.rightPants.copyFrom(model.rightLeg);
			playerModel.leftPants.copyFrom(model.leftLeg);
		}
	}
}

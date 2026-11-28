package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.lux.WakeGlideRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * The third-person body of the Wake glide, Lux's school movement (blood moveset, stage 3), under the Wake's own wings.
 * Cruising: arms spread low and a little back, the legs trailing together, a slow sway. Stooping: arms swept tight back
 * along the body and the legs driven back, a dive. Pulling up: arms reaching forward and up, legs swinging down under the
 * body, trading speed for height. Read from the caster's live {@code WAKE_GLIDE} cue (its count is the pose), so every
 * viewer sees the glide as it is drawn. Claims the frame while the cue lives.
 */
final class WakeGlidePlayerPose {
	/** Every pose eases in over this many ticks after the latch. */
	private static final float EASE = 3.0F;

	private WakeGlidePlayerPose() {
	}

	static boolean apply(Player player, HumanoidModel<?> model, float partial) {
		int id = player.getId();
		ManipulationVisualPacket glide = ManipulationVisualRenderer.liveCue(id, ManipulationVisuals.Form.WAKE_GLIDE);
		if (glide == null || glide.count() == WakeGlideRules.CUE_CROWN) return false;
		double time = AnimationTime.gameTime(player.level(), (double) partial);
		float age = ManipulationVisualRenderer.liveCueAge(id, ManipulationVisuals.Form.WAKE_GLIDE, time);
		float in = (float) HemoEasing.smoothstep(Math.min(1.0F, Math.max(0.0F, age) / EASE));
		float sway = Mth.sin((float) time * 0.12F) * 0.06F;
		switch (glide.count()) {
			case WakeGlideRules.CUE_STOOP -> pose(model, in, 0.55F, 0.22F, 0.55F, 0.5F, 0.0F);
			case WakeGlideRules.CUE_PULL_UP -> pose(model, in, -2.4F, 0.35F, -0.35F, -0.15F, sway);
			default -> pose(model, in, 0.25F, 1.15F, 0.3F, 0.22F, sway);
		}
		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
			playerModel.rightPants.copyFrom(model.rightLeg);
			playerModel.leftPants.copyFrom(model.leftLeg);
		}
		return true;
	}

	/** Both arms to {@code armX} / {@code armSpread}, the legs to {@code leadLeg} and {@code trailLeg}, mirrored. */
	private static void pose(HumanoidModel<?> model, float weight, float armX, float armSpread, float leadLeg, float trailLeg, float sway) {
		model.rightArm.xRot = Mth.lerp(weight, model.rightArm.xRot, armX + sway);
		model.leftArm.xRot = Mth.lerp(weight, model.leftArm.xRot, armX - sway);
		model.rightArm.yRot = Mth.lerp(weight, model.rightArm.yRot, 0.0F);
		model.leftArm.yRot = Mth.lerp(weight, model.leftArm.yRot, 0.0F);
		model.rightArm.zRot = Mth.lerp(weight, model.rightArm.zRot, armSpread + sway);
		model.leftArm.zRot = Mth.lerp(weight, model.leftArm.zRot, -armSpread + sway);
		model.rightLeg.xRot = Mth.lerp(weight, model.rightLeg.xRot, leadLeg);
		model.leftLeg.xRot = Mth.lerp(weight, model.leftLeg.xRot, trailLeg);
		model.rightLeg.zRot = Mth.lerp(weight, model.rightLeg.zRot, 0.03F);
		model.leftLeg.zRot = Mth.lerp(weight, model.leftLeg.zRot, -0.03F);
	}
}

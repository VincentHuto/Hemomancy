package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.CauteryVisualRules;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/**
 * The third-person body behind Cautery, Flammeus's school guard (blood moveset, stage 3): the off forearm comes up and
 * forward, palm out toward where the vent will go, following the look's pitch as {@link CauteryVisualRules} has it so
 * {@code CauteryGuardGeometry} crusts the arm the model raises; the Staff arm drops low and back. Read from the live
 * {@code CAUTERY_GUARD} cue, so every viewer poses the guard as it is drawn. A blow knocks the arm back a little.
 * Claims the frame while the cue lives.
 */
final class CauteryGuardPlayerPose {
	private CauteryGuardPlayerPose() {
	}

	static boolean apply(Player player, HumanoidModel<?> model, float partial) {
		double time = AnimationTime.gameTime(player.level(), (double) partial);
		float age = ManipulationVisualRenderer.liveCueAge(player.getId(), ManipulationVisuals.Form.CAUTERY_GUARD, time);
		if (age < 0) return false;
		float raise = (float) HemoEasing.smoothstep(CauteryVisualRules.raised(age));
		float struck = player.hurtTime > 0 ? Mth.sin((player.hurtDuration - player.hurtTime + partial) / Math.max(1, player.hurtDuration)
				* Mth.PI) * 0.35F : 0.0F;
		boolean mainRight = player.getMainArm() == HumanoidArm.RIGHT;
		ModelPart guard = mainRight ? model.leftArm : model.rightArm;
		ModelPart staff = mainRight ? model.rightArm : model.leftArm;
		// Away from the body's middle, for the Staff arm hanging back.
		float outward = mainRight ? 1.0F : -1.0F;
		float angle = (float) CauteryVisualRules.armAngle(player.getViewXRot(partial));
		guard.xRot = Mth.lerp(raise, guard.xRot, -angle + struck);
		guard.yRot = Mth.lerp(raise, guard.yRot, 0.0F);
		guard.zRot = Mth.lerp(raise, guard.zRot, 0.0F);
		staff.xRot = Mth.lerp(raise, staff.xRot, 0.4F);
		staff.yRot = Mth.lerp(raise, staff.yRot, outward * 0.2F);
		staff.zRot = Mth.lerp(raise, staff.zRot, outward * 0.15F);
		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
		}
		return true;
	}
}

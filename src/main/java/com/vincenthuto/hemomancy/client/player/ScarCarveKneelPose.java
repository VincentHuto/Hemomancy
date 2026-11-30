package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.client.data.ScarCarveClientData;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/**
 * The body left kneeling in the Chamber while its owner's view is out over the brain (scar carving, 2026-11-29): it
 * sinks onto both knees with the shins laid back along the floor, the scalpel hand raised high, the paper held out
 * before it, the head bowed. Only the local player's own body takes it, read from {@link ScarCarveClientData}: no one
 * else's carve is ever sent.
 */
final class ScarCarveKneelPose {
	/** How far the body sinks onto its knees, in model pixels. */
	private static final float DROP = 10.0F;

	private ScarCarveKneelPose() {
	}

	static boolean apply(Player player, HumanoidModel<?> model, float partialTick) {
		if (player != Minecraft.getInstance().player || !ScarCarveClientData.isActive()) return false;
		float sway = Mth.sin(AnimationTime.age(player, partialTick) * 0.09F) * 0.04F;
		model.head.y = DROP;
		model.body.y = DROP;
		model.rightArm.y = 2.0F + DROP;
		model.leftArm.y = 2.0F + DROP;
		model.rightLeg.y = 12.0F + DROP;
		model.leftLeg.y = 12.0F + DROP;
		model.rightLeg.z = 0.0F;
		model.leftLeg.z = 0.0F;
		model.body.xRot = 0.08F;
		model.body.yRot = 0.0F;
		model.body.zRot = 0.0F;
		model.head.xRot = 0.42F;
		model.head.yRot = 0.0F;
		model.head.zRot = 0.0F;
		model.rightLeg.xRot = Mth.HALF_PI;
		model.leftLeg.xRot = Mth.HALF_PI;
		model.rightLeg.yRot = 0.1F;
		model.leftLeg.yRot = -0.1F;
		model.rightLeg.zRot = 0.0F;
		model.leftLeg.zRot = 0.0F;
		boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
		ModelPart blade = rightHanded ? model.rightArm : model.leftArm;
		ModelPart paper = rightHanded ? model.leftArm : model.rightArm;
		float side = rightHanded ? 1.0F : -1.0F;
		blade.xRot = -2.55F + sway;
		blade.yRot = -0.12F * side;
		blade.zRot = 0.06F * side;
		paper.xRot = -1.15F - sway * 0.5F;
		paper.yRot = 0.28F * side;
		paper.zRot = 0.0F;
		model.hat.copyFrom(model.head);
		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.jacket.copyFrom(model.body);
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
			playerModel.rightPants.copyFrom(model.rightLeg);
			playerModel.leftPants.copyFrom(model.leftLeg);
		}
		return true;
	}
}

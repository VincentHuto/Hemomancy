package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.CrasisGauges;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/**
 * Third person: a player looking at their Crasis Gauge (2026-12-03). The off-hand forearm comes up in front of the
 * chest, turned in so the face looks back at the eyes, and the head dips toward it, blended by how far the wrist is
 * raised. Watchers see the arm, never the reading.
 */
final class CrasisGlancePose {
	private static final float ARM_X = -1.25F;
	private static final float ARM_IN = 0.45F;
	private static final float HEAD_DIP = 0.25F;

	private CrasisGlancePose() {
	}

	static boolean apply(Player player, HumanoidModel<?> model, float partial) {
		float raised = CrasisGlance.progress(player, partial);
		if (raised <= 0.001F) return false;
		boolean left = CrasisGauges.arm(player) == HumanoidArm.LEFT;
		ModelPart arm = left ? model.leftArm : model.rightArm;
		// Toward the body's middle: a left arm turns with +Y, a right arm with -Y.
		float in = left ? 1.0F : -1.0F;
		arm.xRot = HemoEasing.lerp(arm.xRot, ARM_X, raised);
		arm.yRot = HemoEasing.lerp(arm.yRot, in * ARM_IN, raised);
		arm.zRot = HemoEasing.lerp(arm.zRot, 0.0F, raised);
		model.head.xRot = HemoEasing.lerp(model.head.xRot, model.head.xRot + HEAD_DIP, raised);
		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
			playerModel.hat.copyFrom(model.head);
		}
		return true;
	}
}

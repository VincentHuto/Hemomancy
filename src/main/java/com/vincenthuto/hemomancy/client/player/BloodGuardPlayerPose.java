package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/**
 * The third-person body behind the plain blood guard (blood moveset, stage 1): the off forearm comes up across the chest,
 * where {@code BloodGuardGeometry} hardens it into the fan, and the Staff arm drops low and back. The arm rises over the
 * guard's raise and a hit taken while guarding knocks it back a little. Claims the frame while the guard is up.
 */
final class BloodGuardPlayerPose {
	private BloodGuardPlayerPose() {
	}

	static boolean apply(Player player, HumanoidModel<?> model, float partial) {
		if (!GuardService.guarding(player)) return false;
		float raise = (float) HemoEasing.smoothstep((double) GuardRules.raise(player.getTicksUsingItem() + partial));
		float struck = player.hurtTime > 0 ? GuardRules.struck(player.hurtDuration - player.hurtTime + partial) : 0.0F;
		boolean mainRight = player.getMainArm() == HumanoidArm.RIGHT;
		ModelPart shield = mainRight ? model.leftArm : model.rightArm;
		ModelPart staff = mainRight ? model.rightArm : model.leftArm;
		// Toward the body's middle: the guarding arm crosses the chest.
		float inward = mainRight ? 1.0F : -1.0F;
		shield.xRot = Mth.lerp(raise, shield.xRot, -1.35F + struck * 0.30F);
		shield.yRot = Mth.lerp(raise, shield.yRot, inward * 0.85F);
		shield.zRot = Mth.lerp(raise, shield.zRot, inward * -0.20F);
		staff.xRot = Mth.lerp(raise, staff.xRot, 0.35F);
		staff.yRot = Mth.lerp(raise, staff.yRot, -inward * 0.25F);
		staff.zRot = Mth.lerp(raise, staff.zRot, -inward * 0.10F);
		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
		}
		return true;
	}
}

package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.client.data.SpecularPaneClientState;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxLooksRules;
import com.vincenthuto.hemomancy.common.manipulation.lux.SpecularPaneRules;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/**
 * The third-person body behind the Specular Pane, Lux's school guard (blood moveset, stage 3): the off forearm reaches
 * forward and down to where the veins enter the glass, palm out, following the look's pitch as the pane does; the Staff
 * arm drops low and back. A glared blow jolts the arm back once. Read from {@link SpecularPaneClientState}, so every
 * viewer poses the pane as it is drawn; the arm comes down over the lower's fray. Claims the frame while the pane stands
 * or frays.
 */
final class SpecularPanePlayerPose {
	/** The arm's angle below level, reaching for the glass's base at a level look, and how much of the pitch it follows. */
	private static final float REACH_DOWN = 0.63F, PITCH_SHARE = 0.6F;

	private SpecularPanePlayerPose() {
	}

	static boolean apply(Player player, HumanoidModel<?> model, float partial) {
		SpecularPaneClientState.Pane pane = SpecularPaneClientState.of(player.getId());
		if (pane == null) return false;
		double time = AnimationTime.gameTime(player.level(), (double) partial);
		double lowered = pane.loweredAt() < 0 ? 0.0D : LuxLooksRules.lowered(time - pane.loweredAt());
		if (lowered >= 1.0D) return false;
		float raise = (float) (HemoEasing.smoothstep(LuxLooksRules.phase(time - pane.raisedAt(), 0.0D, SpecularPaneRules.RAISE_TICKS))
				* (1.0D - HemoEasing.smoothstep(lowered)));
		float jolt = pane.struckAt() < 0 ? 0.0F : (float) LuxLooksRules.overshoot(time - pane.struckAt()) * 2.5F;
		boolean mainRight = player.getMainArm() == HumanoidArm.RIGHT;
		ModelPart guard = mainRight ? model.leftArm : model.rightArm;
		ModelPart staff = mainRight ? model.rightArm : model.leftArm;
		float outward = mainRight ? 1.0F : -1.0F;
		float pitch = player.getViewXRot(partial) * Mth.DEG_TO_RAD;
		float reach = -Mth.HALF_PI + REACH_DOWN + Mth.clamp(pitch, -0.9F, 0.9F) * PITCH_SHARE;
		guard.xRot = Mth.lerp(raise, guard.xRot, reach + jolt);
		guard.yRot = Mth.lerp(raise, guard.yRot, outward * 0.12F);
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

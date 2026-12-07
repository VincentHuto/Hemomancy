package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.event.LivingStaffMorphClientEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import org.joml.Matrix4f;

/**
 * The hold a school's first-person Staff pose starts from (BM-155). While the Staff is in use vanilla draws it in the
 * bow draw, so a move whose pose begins or fades inside a hold eases out of that draw and back into it, never by way of
 * the plain hold: at weight 0 this is the hold the Staff is drawn in without the move, at weight 1 the plain hold every
 * move's offsets are measured from.
 */
public final class StaffHoldPose {
	private StaffHoldPose() {
	}

	/**
	 * Applies the hold a move's offsets go on top of: the plain held-item transform, blended from the bow draw by
	 * {@code weight} (the move's own, 0 to 1) while {@code stack} is the item in use in {@code arm}.
	 */
	public static void base(PoseStack poses, Player player, HumanoidArm arm, ItemStack stack, float partial,
			float equipProgress, float swingProgress, float weight) {
		if (weight >= 0.999F || !inBowDraw(player, arm, stack)) {
			LivingStaffMorphClientEvents.applyHeldItemTransform(poses, arm, equipProgress, swingProgress);
			return;
		}
		PoseStack drawn = new PoseStack();
		bowDraw(drawn, player, arm, stack, equipProgress, partial);
		PoseStack plain = new PoseStack();
		LivingStaffMorphClientEvents.applyHeldItemTransform(plain, arm, equipProgress, swingProgress);
		poses.mulPose(blend(drawn.last().pose(), plain.last().pose(), weight));
	}

	/** {@code drawn} at weight 0, {@code plain} at weight 1, and a straight blend of the two between. */
	static Matrix4f blend(Matrix4f drawn, Matrix4f plain, float weight) {
		return drawn.lerp(plain, Mth.clamp(weight, 0.0F, 1.0F), new Matrix4f());
	}

	/** Whether vanilla draws {@code stack} in {@code arm} in the bow draw this frame: it is the item in use there. */
	public static boolean inBowDraw(Player player, HumanoidArm arm, ItemStack stack) {
		InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
		return player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand
				&& stack.getUseAnimation() == UseAnim.BOW;
	}

	/** Vanilla's first-person bow draw (ItemInHandRenderer), which the Staff is held with while a heavy or a guard is held. */
	public static void bowDraw(PoseStack poses, Player player, HumanoidArm arm, ItemStack stack, float equipProgress,
			float partial) {
		float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		poses.translate(side * 0.56F, -0.52F + equipProgress * -0.6F, -0.72F);
		poses.translate(side * -0.2785682F, 0.18344387F, 0.15731531F);
		poses.mulPose(Axis.XP.rotationDegrees(-13.935F));
		poses.mulPose(Axis.YP.rotationDegrees(side * 35.3F));
		poses.mulPose(Axis.ZP.rotationDegrees(side * -9.785F));
		float held = stack.getUseDuration(player) - (player.getUseItemRemainingTicks() - partial + 1.0F);
		float draw = Math.min(1.0F, (held / 20.0F * (held / 20.0F) + held / 20.0F * 2.0F) / 3.0F);
		if (draw > 0.1F) poses.translate(0.0F, Mth.sin((held - 0.1F) * 1.3F) * (draw - 0.1F) * 0.004F, 0.0F);
		poses.translate(0.0F, 0.0F, draw * 0.04F);
		poses.scale(1.0F, 1.0F, 1.0F + draw * 0.2F);
		poses.mulPose(Axis.YN.rotationDegrees(side * 45.0F));
	}
}

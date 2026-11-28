package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.event.LivingStaffMorphClientEvents;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffItem;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.ShadeStepRules;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlipRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Tenebris's moveset poses (blood moveset, stage 3), read from the school's cues so every client poses the same caster
 * alike. Third person, a claiming entry of {@code PlayerAnimationRegistry.THIRD_PERSON}:
 * <ul>
 * <li>the slip drawn: hunched a little lower over the sneak, the Staff held close and low across the body, the free arm
 * hanging loose behind the hip, the stance staggered, swaying on a slow breath;</li>
 * <li>a blow slipped: the body leans away from where the blow came, a blow from the front bending it back, and the arm on
 * the struck side is flung out with the shed shade; it overshoots through the hang and settles, then leaves the frame
 * to the plain block standing in while the slip re-forms;</li>
 * <li>the shade step: the body lands low, drawn up out of the pool with the arms trailing back and the legs in a stride,
 * and straightens over the rise.</li>
 * </ul>
 * First person, {@link #firstPerson} tucks the held Staff aside out of a slipped blow's way and dips it on a step.
 */
public final class TenebrisMovesetPlayerPose {
	/** The dodge out of a slip keeps the frame this long past the hang, blending back. */
	private static final float DODGE_OUT_TICKS = 4.0F;
	/** The step's landing blends out over this long past the rise. */
	private static final float STEP_OUT_TICKS = 3.0F;
	/** First person: how far the Staff tucks aside from a slipped blow, in blocks and degrees, and dips on a step. */
	private static final float FIRST_TUCK = 0.12F, FIRST_TUCK_DEGREES = 14.0F, FIRST_DIP = 0.16F;

	private TenebrisMovesetPlayerPose() {
	}

	/** Third person; true when one of Tenebris's moves claims the frame. */
	static boolean apply(Player player, HumanoidModel<?> model, float partial) {
		double now = AnimationTime.gameTime(player.level(), (double) partial);
		boolean claimed = slip(player, model, now) || step(player, model, now);
		if (claimed && model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
			playerModel.rightPants.copyFrom(model.rightLeg);
			playerModel.leftPants.copyFrom(model.leftLeg);
			playerModel.jacket.copyFrom(model.body);
		}
		return claimed;
	}

	private static boolean slip(Player player, HumanoidModel<?> model, double now) {
		ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(player.getId(), ManipulationVisuals.Form.VEIL_SLIP);
		if (cue == null) return false;
		boolean right = player.getMainArm() == HumanoidArm.RIGHT;
		ModelPart staff = right ? model.rightArm : model.leftArm;
		ModelPart free = right ? model.leftArm : model.rightArm;
		// The sign that turns the Staff arm out from the body; the free arm's is the other.
		float out = right ? 1.0F : -1.0F;
		if (cue.count() == VeilSlipRules.CUE_DRAWN) {
			double since = TenebrisMovesetPoseState.sinceSlip(player.getId(), VeilSlipRules.CUE_DRAWN, now);
			if (since < 0) since = ManipulationVisualRenderer.liveCueAge(player.getId(), ManipulationVisuals.Form.VEIL_SLIP, now);
			stance(model, staff, free, out, (float) VeilSlipRules.raised(since), now);
			return true;
		}
		double since = TenebrisMovesetPoseState.sinceSlip(player.getId(), VeilSlipRules.CUE_SLIPPED, now);
		float dodge = dodge(since);
		if (dodge <= 0.001F) return false;
		stance(model, staff, free, out, 1.0F, now);
		// Where the blow came from, in the body's own frame.
		Vec3 d = cue.to().subtract(cue.from()).subtract(0.0D, 1.0D, 0.0D);
		Vec3 blow = new Vec3(d.x, 0.0D, d.z);
		blow = blow.lengthSqr() < 1.0E-6D ? Vec3.ZERO : blow.normalize();
		double yaw = Math.toRadians(player.yBodyRot);
		float fromRight = (float) blow.dot(new Vec3(-Math.cos(yaw), 0.0D, -Math.sin(yaw)));
		float fromFront = (float) blow.dot(new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw)));
		// Away from the blow: sideways from a blow at the side, bent back from one in front.
		model.body.zRot += fromRight * 0.32F * dodge;
		model.body.xRot -= Math.max(0.0F, fromFront) * 0.22F * dodge;
		// The arm on the struck side is flung out with the shed shade.
		ModelPart struck = fromRight >= 0.0F ? model.rightArm : model.leftArm;
		struck.zRot += (fromRight >= 0.0F ? 1.0F : -1.0F) * 0.55F * dodge * Math.abs(fromRight);
		return true;
	}

	/** The slip's stance, blended in by {@code weight}: relative to the sneak the guard is held in. */
	private static void stance(HumanoidModel<?> model, ModelPart staff, ModelPart free, float out, float weight, double now) {
		if (weight <= 0.001F) return;
		model.body.xRot += 0.12F * weight;
		model.head.xRot -= 0.1F * weight;
		model.body.zRot += out * 0.04F * (float) Math.sin(now * 0.2D) * weight;
		// The Staff close and low across the body; the free arm loose behind the hip.
		blend(staff, -0.4F, out * 0.35F, out * 0.05F, weight);
		blend(free, 0.42F, 0.0F, -out * 0.28F, weight);
		blend(model.rightLeg, model.rightLeg.xRot - 0.12F, 0.0F, 0.06F, weight);
		blend(model.leftLeg, model.leftLeg.xRot + 0.16F, 0.0F, -0.06F, weight);
	}

	/**
	 * How far the body has dodged a slipped blow, {@code since} ticks after it: in over the struck phase, an overshoot
	 * through the hang, then out. Zero before and after.
	 */
	private static float dodge(double since) {
		if (since < 0 || since >= VeilSlipRules.HANG_END + DODGE_OUT_TICKS) return 0.0F;
		if (since < VeilSlipRules.STRUCK_END) return (float) HemoEasing.easeInOutCubic(since / VeilSlipRules.STRUCK_END);
		if (since < VeilSlipRules.HANG_END)
			return 1.0F + 0.25F * (float) Math.sin(Math.PI * (since - VeilSlipRules.STRUCK_END)
					/ (VeilSlipRules.HANG_END - VeilSlipRules.STRUCK_END));
		return 1.0F - HemoEasing.smoothstep((float) ((since - VeilSlipRules.HANG_END) / DODGE_OUT_TICKS));
	}

	private static boolean step(Player player, HumanoidModel<?> model, double now) {
		double age = TenebrisMovesetPoseState.sinceStepped(player.getId(), now);
		float weight = stepWeight(age);
		if (weight <= 0.001F) return false;
		float low = (float) (1.0D - ShadeStepRules.rise(age));
		model.body.xRot += 0.45F * low * weight;
		// Drawn up out of the pool: the arms trail back and out, the legs in a stride, straightening as the body rises.
		float arms = weight * (0.4F + 0.6F * low);
		blend(model.rightArm, 0.75F, 0.0F, 0.35F, arms);
		blend(model.leftArm, 0.75F, 0.0F, -0.35F, arms);
		blend(model.rightLeg, -0.55F, 0.0F, 0.08F, low * weight);
		blend(model.leftLeg, 0.35F, 0.0F, -0.08F, low * weight);
		return true;
	}

	/** How much of the step's pose holds {@code age} ticks after the landing: all of it to the rise's end, then out. */
	private static float stepWeight(double age) {
		if (age < 0 || age >= ShadeStepRules.RISE_END + STEP_OUT_TICKS) return 0.0F;
		return 1.0F - HemoEasing.smoothstep((float) ((age - ShadeStepRules.RISE_END) / STEP_OUT_TICKS));
	}

	/**
	 * First person: a slipped blow tucks the held Staff aside and down, overshooting through the hang; a shade step dips
	 * it low and brings it up with the rise. Returns false (vanilla's transform) when neither is live.
	 */
	public static boolean firstPerson(PoseStack poses, Player player, HumanoidArm arm, ItemStack stack, float partial,
			float equipProgress, float swingProgress) {
		if (!(stack.getItem() instanceof LivingStaffItem) || arm != player.getMainArm()) return false;
		double now = AnimationTime.gameTime(player.level(), (double) partial);
		float tuck = dodge(TenebrisMovesetPoseState.sinceSlip(player.getId(), VeilSlipRules.CUE_SLIPPED, now));
		double stepped = TenebrisMovesetPoseState.sinceStepped(player.getId(), now);
		float dip = stepWeight(stepped) * (float) (1.0D - ShadeStepRules.rise(stepped));
		if (tuck <= 0.001F && dip <= 0.001F) return false;
		float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		LivingStaffMorphClientEvents.applyHeldItemTransform(poses, arm, equipProgress, swingProgress);
		poses.translate(side * FIRST_TUCK * tuck, -FIRST_DIP * dip - 0.05F * tuck, 0.0F);
		poses.mulPose(Axis.ZP.rotationDegrees(-side * FIRST_TUCK_DEGREES * tuck));
		return true;
	}

	private static void blend(ModelPart part, float x, float y, float z, float weight) {
		part.xRot = HemoEasing.lerp(part.xRot, x, weight);
		part.yRot = HemoEasing.lerp(part.yRot, y, weight);
		part.zRot = HemoEasing.lerp(part.zRot, z, weight);
	}
}

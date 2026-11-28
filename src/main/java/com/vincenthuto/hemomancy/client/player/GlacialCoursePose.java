package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.client.data.GlacialCourseClientState;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/**
 * The third-person body on a Glacial Course (Congeatio's movement, blood moveset stage 3): a low skater's slide. The
 * body drops and leans into the run, the leading leg bends under it on the ice it lays, the trailing leg reaches back
 * along the track, the off arm swings out for balance and the Staff arm trails low. It settles in over the first three
 * ticks of the course and claims the frame while the course runs, for the caster and for anyone watching, from the
 * course's keyed cue ({@link GlacialCourseClientState}). First person keeps the hands as they are: the track and the
 * spray carry the move there.
 */
final class GlacialCoursePose {
	/** Ticks the slide takes to settle in. */
	private static final float SETTLE_TICKS = 3.0F;

	private GlacialCoursePose() {
	}

	static boolean apply(Player player, HumanoidModel<?> model, float partial) {
		if (!GlacialCourseClientState.sliding(player)) return false;
		GlacialCourseClientState.Run run = GlacialCourseClientState.run(player.getId());
		float age = run == null ? SETTLE_TICKS : (float) (player.level().getGameTime() - run.born()) + partial;
		float low = HemoEasing.smoothstep(Mth.clamp(age / SETTLE_TICKS, 0.0F, 1.0F));
		// A paving hold rides a little lower and steadier than the slide.
		float paving = run != null && run.paving() ? 1.0F : 0.0F;
		float sway = Mth.sin(age * 0.35F) * 0.06F * (1.0F - paving * 0.5F);
		boolean mainRight = player.getMainArm() == HumanoidArm.RIGHT;
		ModelPart staff = mainRight ? model.rightArm : model.leftArm;
		ModelPart balance = mainRight ? model.leftArm : model.rightArm;
		ModelPart lead = mainRight ? model.leftLeg : model.rightLeg;
		ModelPart trail = mainRight ? model.rightLeg : model.leftLeg;
		float outward = mainRight ? 1.0F : -1.0F;

		// The crouch: the body leans into the run and everything drops as vanilla's sneak drops it.
		model.body.xRot = Mth.lerp(low, model.body.xRot, 0.55F + paving * 0.08F);
		model.body.y = Mth.lerp(low, model.body.y, 3.6F);
		model.head.y = Mth.lerp(low, model.head.y, 4.4F);
		model.hat.y = model.head.y;
		model.head.xRot = Mth.lerp(low, model.head.xRot, model.head.xRot - 0.35F);
		model.rightArm.y = Mth.lerp(low, model.rightArm.y, 5.4F);
		model.leftArm.y = Mth.lerp(low, model.leftArm.y, 5.4F);

		// The leading leg bends under the body; the trailing leg reaches back along the track.
		lead.xRot = Mth.lerp(low, lead.xRot, -0.95F + sway);
		lead.yRot = Mth.lerp(low, lead.yRot, outward * 0.12F);
		lead.zRot = Mth.lerp(low, lead.zRot, 0.0F);
		lead.z = Mth.lerp(low, lead.z, 2.0F);
		lead.y = Mth.lerp(low, lead.y, 12.4F);
		trail.xRot = Mth.lerp(low, trail.xRot, 0.85F - sway);
		trail.yRot = Mth.lerp(low, trail.yRot, -outward * 0.18F);
		trail.zRot = Mth.lerp(low, trail.zRot, -outward * 0.08F);
		trail.z = Mth.lerp(low, trail.z, 5.2F);
		trail.y = Mth.lerp(low, trail.y, 11.0F);

		// The off arm out wide for balance; the Staff arm trailing low behind.
		balance.xRot = Mth.lerp(low, balance.xRot, -0.55F + sway * 2.0F);
		balance.yRot = Mth.lerp(low, balance.yRot, 0.0F);
		balance.zRot = Mth.lerp(low, balance.zRot, outward * 1.05F);
		staff.xRot = Mth.lerp(low, staff.xRot, 0.65F);
		staff.yRot = Mth.lerp(low, staff.yRot, outward * 0.2F);
		staff.zRot = Mth.lerp(low, staff.zRot, -outward * 0.35F);

		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
			playerModel.rightPants.copyFrom(model.rightLeg);
			playerModel.leftPants.copyFrom(model.leftLeg);
			playerModel.jacket.copyFrom(model.body);
		}
		return true;
	}
}

package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The third-person pose of a player sitting in a Transfusion Chair: the torso laid back against the reclined back, the
 * legs out along the dropped leg rest, the left arm on its padded rest and the right arm, on the Drip Stand's side,
 * laid out on the arm board where the cannula goes in. It applies whether or not a line runs, last of the registry's
 * poses. The seat holds the sitter's body square to the chair, so the arm lies on the board; {@link #forearm} is where
 * the line meets that arm.
 */
public final class TransfusionChairPose {
	/** How far the torso lies back, in radians (the chair's back is reclined 22.5 degrees). */
	private static final float RECLINE = 0.36F;
	/** The legs, forward and a little down along the leg rest; the knees a little apart. */
	private static final float LEG_X = -1.24F, LEG_SPREAD = 0.08F;
	/** The right arm out on the arm board; the left on its padded rest. */
	private static final float RIGHT_ARM_X = -0.78F, RIGHT_ARM_Z = 0.30F;
	private static final float LEFT_ARM_X = -0.58F, LEFT_ARM_Z = -0.10F;
	/** The head eases back against the headrest. */
	private static final float HEAD_LEAN = -0.12F;
	/** The model's pixels to blocks, at the player renderer's 0.9375 scale. */
	private static final double PIXEL = 0.9375D / 16.0D;
	/** Where the cannula sits on the right forearm, in the arm's own pixels (the wrist end of the forearm). */
	private static final float WRIST_X = -1.0F, WRIST_Y = 8.5F;

	private TransfusionChairPose() {
	}

	public static boolean isSeated(LivingEntity entity) {
		return entity.getVehicle() instanceof TransfusionSeatEntity;
	}

	public static void applyModelPose(LivingEntity entity, HumanoidModel<?> model) {
		if (!isSeated(entity)) return;
		float cos = Mth.cos(RECLINE), sin = Mth.sin(RECLINE);
		model.body.xRot = -RECLINE;
		model.body.yRot = 0.0F;
		model.body.zRot = 0.0F;
		// The body turns about the neck, so the hips swing forward and the legs and shoulders follow them.
		model.rightLeg.y = 12.0F * cos;
		model.rightLeg.z = -12.0F * sin;
		model.leftLeg.y = 12.0F * cos;
		model.leftLeg.z = -12.0F * sin;
		model.rightLeg.xRot = LEG_X;
		model.rightLeg.yRot = LEG_SPREAD;
		model.rightLeg.zRot = 0.0F;
		model.leftLeg.xRot = LEG_X;
		model.leftLeg.yRot = -LEG_SPREAD;
		model.leftLeg.zRot = 0.0F;
		model.rightArm.y = 2.0F * cos;
		model.rightArm.z = -2.0F * sin;
		model.leftArm.y = 2.0F * cos;
		model.leftArm.z = -2.0F * sin;
		model.rightArm.xRot = RIGHT_ARM_X;
		model.rightArm.yRot = 0.0F;
		model.rightArm.zRot = RIGHT_ARM_Z;
		model.leftArm.xRot = LEFT_ARM_X;
		model.leftArm.yRot = 0.0F;
		model.leftArm.zRot = LEFT_ARM_Z;
		model.head.xRot += HEAD_LEAN;
		model.hat.copyFrom(model.head);
	}

	/**
	 * Where the line meets the seated player's right forearm, in the world: the arm's pose above worked through the
	 * model's pixels and turned by the body's yaw.
	 */
	public static Vec3 forearm(LivingEntity entity, float partialTick) {
		float cos = Mth.cos(RECLINE), sin = Mth.sin(RECLINE);
		// The wrist in the arm's own pixels, turned by the arm's x then z rotation, then moved to the shoulder.
		double x = WRIST_X, y = WRIST_Y, z = 0.0D;
		double y1 = y * Math.cos(RIGHT_ARM_X) - z * Math.sin(RIGHT_ARM_X);
		double z1 = y * Math.sin(RIGHT_ARM_X) + z * Math.cos(RIGHT_ARM_X);
		double x2 = x * Math.cos(RIGHT_ARM_Z) - y1 * Math.sin(RIGHT_ARM_Z);
		double y2 = x * Math.sin(RIGHT_ARM_Z) + y1 * Math.cos(RIGHT_ARM_Z);
		double mx = -5.0D + x2, my = 2.0D * cos + y2, mz = -2.0D * sin + z1;
		// Model -x is the body's right, -z its front, and y runs down from 24 pixels above the feet.
		float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
		Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
		Vec3 right = new Vec3(-Mth.cos(yaw), 0.0D, -Mth.sin(yaw));
		return entity.getPosition(partialTick)
				.add(right.scale(-mx * PIXEL))
				.add(forward.scale(-mz * PIXEL))
				.add(0.0D, (24.0D - my) * PIXEL, 0.0D);
	}
}

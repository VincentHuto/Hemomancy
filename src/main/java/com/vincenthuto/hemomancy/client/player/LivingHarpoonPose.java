package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.entity.projectile.HarpoonHeadEntity;
import com.vincenthuto.hemomancy.client.data.HarpoonHeadClientState;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.HarpoonRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingHarpoonItem;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Living Harpoon's own poses outside its strokes (2026-12-10), third and first person: the draw (the shaft wound back
 * over the weapon shoulder, the free arm laid out toward the mark), the release and its follow-through (the arm brought
 * over and down across the body, read from the young head's age), the line held while the head is out, the braced heave
 * while a lodged body is hauled in, and the arms out ahead while the head drags its thrower. The sneak-use guard and the
 * weapon-art strokes and carry keep their own poses. Each head's state is eased in over a few ticks from when this
 * client first saw it in that state.
 */
public final class LivingHarpoonPose {
	/** Ticks of the release's follow-through, counted on the head from its spawn. */
	private static final float FOLLOW_TICKS = 12F;
	/** Ticks a new state of the head takes to blend in. */
	private static final float SETTLE_TICKS = 5F;

	/** Third-person keys (raw model angles, right-handed). */
	private static final ArmPose DRAWN = new ArmPose(-2.90F, .18F, .10F, .48F, 1, -1.42F, .42F, 0);
	private static final ArmPose RELEASED = new ArmPose(-.72F, -.62F, 0, -.46F, 1, -.55F, .70F, 0);
	private static final ArmPose LINE = new ArmPose(-.46F, -.30F, 0, -.10F, 1, -1.15F, .34F, 0);
	private static final ArmPose HAUL = new ArmPose(-.10F, -.36F, 0, .30F, 1, -.82F, .46F, 0);
	private static final ArmPose DRAGGED = new ArmPose(-.62F, -.20F, 0, -.18F, 1, -1.40F, .24F, 0);
	private static final ArmPose CARRY = new ArmPose(LivingHarpoonMotions.CARRY_X, -LivingHarpoonMotions.CARRY_Y, 0, 0, 1,
			LivingHarpoonMotions.CARRY_OFF_X, LivingHarpoonMotions.CARRY_OFF_Y, 0);

	private static final Map<HarpoonHeadEntity, Seen> SEEN = new WeakHashMap<>();

	private record Seen(HarpoonHeadEntity.State state, double since, Pose from) {
	}

	/** A blended pose: the third-person arms and the first-person hand offset (blocks) and turn (radians). */
	private record Pose(ArmPose arms, float x, float y, float z, float pitch, float roll) {
		static Pose lerp(float t, Pose a, Pose b) {
			return new Pose(blend(t, a.arms, b.arms), Mth.lerp(t, a.x, b.x), Mth.lerp(t, a.y, b.y), Mth.lerp(t, a.z, b.z),
					Mth.lerp(t, a.pitch, b.pitch), Mth.lerp(t, a.roll, b.roll));
		}
	}

	private static final Pose FP_CARRY = new Pose(CARRY, 0, 0, 0, 0, 0);
	/** First person, from the spear family's carry: drawn back toward the eye and down, the point still to the left and the
	 * shaft clear of the crosshair; the haul braced in toward the chest, the socket left of centre. */
	private static final Pose FP_DRAWN = new Pose(DRAWN, 0, -.12F, .20F, 0, .18F);
	private static final Pose FP_RELEASED = new Pose(RELEASED, -.08F, -.04F, -.42F, -.18F, .10F);
	private static final Pose FP_LINE = new Pose(LINE, -.04F, .02F, -.12F, -.10F, 0);
	private static final Pose FP_HAUL = new Pose(HAUL, -.04F, -.08F, .14F, 0, .10F);
	private static final Pose FP_DRAGGED = new Pose(DRAGGED, -.06F, .05F, -.22F, -.14F, 0);

	private LivingHarpoonPose() {
	}

	/** The third-person entry of {@code PlayerAnimationRegistry}: claims the frame while the draw, throw or haul runs. */
	public static boolean thirdPerson(LivingEntity entity, HumanoidModel<?> model, float partialTick) {
		if (!(entity instanceof Player player)) return false;
		Pose pose = pose(player, partialTick);
		if (pose == null) return false;
		boolean right = player.getMainArm() == HumanoidArm.RIGHT;
		ArmPose.apply(model, mirrored(pose.arms(), right), right, true);
		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
		}
		return true;
	}

	/** The first-person hand: the carry, then this pose's own offset; false leaves the frame to the weapon-art pose. */
	public static boolean firstPerson(PoseStack poses, LivingEntity holder, HumanoidArm arm, ItemStack stack, float equip,
			float partialTick) {
		if (!(holder instanceof Player player) || player.getMainHandItem() != stack) return false;
		Pose pose = pose(player, partialTick);
		if (pose == null) return false;
		boolean right = arm == HumanoidArm.RIGHT;
		float side = right ? 1 : -1;
		poses.translate(right ? .56F : -.56F, -.52F - equip * .6F, -.72F);
		poses.translate(side * LivingHarpoonMotions.CARRY_FP_X, LivingHarpoonMotions.CARRY_FP_Y, LivingHarpoonMotions.CARRY_FP_Z);
		poses.mulPose(Axis.YP.rotation(side * LivingHarpoonMotions.CARRY_FP_YAW));
		poses.mulPose(Axis.XP.rotation(LivingHarpoonMotions.CARRY_FP_PITCH));
		poses.mulPose(Axis.ZP.rotation(side * LivingHarpoonMotions.CARRY_FP_ROLL));
		poses.translate(side * pose.x(), pose.y(), pose.z());
		poses.mulPose(Axis.XP.rotation(pose.pitch()));
		poses.mulPose(Axis.ZP.rotation(side * pose.roll()));
		return true;
	}

	/** The pose {@code player} takes this frame, or null when none of the harpoon's own poses applies. */
	@Nullable
	private static Pose pose(Player player, float partialTick) {
		ItemStack stack = player.getMainHandItem();
		if (!(stack.getItem() instanceof LivingHarpoonItem) || FormGuard.channelling(player)) return null;
		double now = AnimationTime.gameTime(player.level(), (double) partialTick);
		if (player.isUsingItem() && player.getUseItem() == stack && player.getUsedItemHand() == InteractionHand.MAIN_HAND) {
			float drawn = Math.min(1, (player.getTicksUsingItem() + partialTick) / HarpoonRules.MIN_DRAW_TICKS);
			Pose pose = Pose.lerp(HemoEasing.smootherstep(drawn), FP_CARRY, FP_DRAWN);
			if (drawn >= 1) {
				// Held at full draw, the arm trembles a little under the weight.
				float tremble = Mth.sin((float) now * 1.9F) * .02F;
				pose = new Pose(new ArmPose(pose.arms().armXRot() + tremble, pose.arms().armYRot(), pose.arms().armZRot(),
						pose.arms().bodyYRot(), 1, pose.arms().offXRot(), pose.arms().offYRot(), pose.arms().offZRot()),
						pose.x(), pose.y() + tremble * .3F, pose.z(), pose.pitch(), pose.roll());
			}
			return pose;
		}
		HarpoonHeadEntity head = HarpoonHeadClientState.of(player);
		if (head == null) return null;
		HarpoonHeadEntity.State state = head.state();
		float age = AnimationTime.age(head, partialTick);
		if (state == HarpoonHeadEntity.State.FLYING && age < FOLLOW_TICKS) return followThrough(age / FOLLOW_TICKS);
		Pose target = switch (state) {
			case HAULING -> heave(now);
			case LODGED_BLOCK -> FP_DRAGGED;
			default -> FP_LINE;
		};
		return settle(head, state, target, now);
	}

	/** The release: over and down across the body at speed, then easing out to hold the line. */
	private static Pose followThrough(float t) {
		if (t < .35F) return Pose.lerp(HemoEasing.smootherstep(t / .35F), FP_DRAWN, FP_RELEASED);
		return Pose.lerp(HemoEasing.smoothstep((t - .35F) / .65F), FP_RELEASED, FP_LINE);
	}

	/** The haul: braced, the shaft heaved in toward the chest and let out a little, in a slow rhythm. */
	private static Pose heave(double now) {
		float beat = (float) (0.5D + 0.5D * Math.sin(now * 0.55D));
		Pose hard = new Pose(new ArmPose(HAUL.armXRot() + .24F, HAUL.armYRot() - .06F, 0, HAUL.bodyYRot() + .14F, 1,
				HAUL.offXRot() + .20F, HAUL.offYRot() + .06F, 0), FP_HAUL.x(), FP_HAUL.y() - .03F, FP_HAUL.z() + .08F,
				FP_HAUL.pitch() + .08F, FP_HAUL.roll());
		return Pose.lerp(HemoEasing.smoothstep(beat), FP_HAUL, hard);
	}

	/** Eases from the pose held when the head was first seen in {@code state} into {@code target}. */
	private static Pose settle(HarpoonHeadEntity head, HarpoonHeadEntity.State state, Pose target, double now) {
		Seen seen = SEEN.get(head);
		if (seen == null || seen.state() != state) {
			Pose from = seen == null ? FP_LINE : currentOf(seen, now);
			seen = new Seen(state, now, from);
			SEEN.put(head, seen);
		}
		float t = (float) Math.min(1.0D, (now - seen.since()) / SETTLE_TICKS);
		return Pose.lerp(HemoEasing.smoothstep(t), seen.from(), target);
	}

	private static Pose currentOf(Seen seen, double now) {
		Pose target = switch (seen.state()) {
			case HAULING -> heave(now);
			case LODGED_BLOCK -> FP_DRAGGED;
			default -> FP_LINE;
		};
		float t = (float) Math.min(1.0D, (now - seen.since()) / SETTLE_TICKS);
		return Pose.lerp(HemoEasing.smoothstep(t), seen.from(), target);
	}

	private static ArmPose blend(float t, ArmPose a, ArmPose b) {
		return new ArmPose(Mth.lerp(t, a.armXRot(), b.armXRot()), Mth.lerp(t, a.armYRot(), b.armYRot()),
				Mth.lerp(t, a.armZRot(), b.armZRot()), Mth.lerp(t, a.bodyYRot(), b.bodyYRot()), 1,
				Mth.lerp(t, a.offXRot(), b.offXRot()), Mth.lerp(t, a.offYRot(), b.offYRot()),
				Mth.lerp(t, a.offZRot(), b.offZRot()));
	}

	private static ArmPose mirrored(ArmPose pose, boolean right) {
		float side = right ? 1 : -1;
		return new ArmPose(pose.armXRot(), side * pose.armYRot(), side * pose.armZRot(), side * pose.bodyYRot(),
				pose.weight(), pose.offXRot(), side * pose.offYRot(), side * pose.offZRot());
	}
}

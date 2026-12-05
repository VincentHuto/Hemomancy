package com.vincenthuto.hemomancy.client.player;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import com.vincenthuto.hemomancy.common.item.weaponart.HeldMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.LINEAR;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;

/**
 * Draws weapon-art moves on players: the move their server cued, played from its start tick on the level clock; while
 * use is held, the heavy's or the channel's wind-up, drawn in as the hold fills; and, between moves, a two-handed
 * weapon's resting grip with the free hand on the haft.
 */
public final class WeaponArtPose {
	/** How a cued move's pose blends in over the model's own: in fast, held, out at the end. */
	static final SwingCurve WEIGHT = SwingCurve.from(0).to(.08F, 1, OUT).to(.88F, 1, LINEAR).to(1, 0, SMOOTH)
			.build();

	/** The blend a cued move plays with: its motion's own, or the shared one. */
	static SwingCurve weightFor(WeaponMotion motion) {
		return motion.blend() != null ? motion.blend() : WEIGHT;
	}
	private static final SwingCurve HOLD = SwingCurve.from(1).build();
	/** A heavy let go from a hold is already in full weight: it only eases out after the strike. */
	private static final SwingCurve HELD_WEIGHT = SwingCurve.from(1).to(.88F, 1, LINEAR).to(1, 0, SMOOTH).build();
	/** Both hands on the grip: the weapon arm a little forward, the free arm across to the haft below it. */
	private static final ArmPose TWO_HANDED_REST = new ArmPose(
			-.85F, -.12F, 0, 0, 1, -1.0F, .55F, 0);

	private WeaponArtPose() {
	}

	/** {@code offHand}: the move is struck by the off hand of a pair worn on both hands ({@link WeaponArtMotions#offHand}). */
	private record Frame(WeaponMotion motion, float progress, SwingCurve weight, boolean offHand) {
		Frame(WeaponMotion motion, float progress, SwingCurve weight) {
			this(motion, progress, weight, false);
		}
	}

	/** The third-person entry of {@code PlayerAnimationRegistry}: claims the frame while a move plays or both hands hold. */
	public static boolean thirdPerson(LivingEntity entity, HumanoidModel<?> model, float partialTick) {
		if (!(entity instanceof Player player)) return false;
		ItemStack stack = player.getMainHandItem();
		if (!(stack.getItem() instanceof WeaponArtItem art)) return false;
		boolean twoHanded = TwoHandLock.locked(player);
		// A pair worn on both hands holds no grip together: each arm carries its own copy as a held item.
		boolean pair = TwoHandLock.mirrored(player);
		Frame frame = frame(player, stack, art, partialTick);
		boolean right = player.getMainArm() == HumanoidArm.RIGHT;
		if (pair) holdPair(player, model, right);
		if (frame == null && (!twoHanded || pair)) return false;
		// The weapon's own use that is no weapon-art hold (the Spear's lunge, a form's guard) keeps its own pose.
		if (frame == null && player.isUsingItem() && player.getUseItem() == stack) return false;
		boolean offhandFree = twoHanded || player.getOffhandItem().isEmpty();
		if (twoHanded && !pair) {
			WeaponArtMotions.Carry carry = WeaponArtMotions.carry(stack.getItem());
			ArmPose.apply(model, mirrored(carry == null ? TWO_HANDED_REST : carry.arms(), right),
					right, true);
		}
		if (frame != null) {
			ArmPose.apply(model,
					frame.motion().thirdPerson(frame.progress(), right, frame.weight()), right, offhandFree);
		}
		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
		}
		return true;
	}

	/** The first-person hand transform for a weapon-art item; false leaves any other item to vanilla. */
	public static boolean firstPerson(PoseStack poses, LivingEntity holder, HumanoidArm arm, ItemStack stack,
			float equip, float partialTick) {
		if (!(stack.getItem() instanceof WeaponArtItem art)) return false;
		boolean right = arm == HumanoidArm.RIGHT;
		Frame frame = holder instanceof Player player && player.getMainHandItem() == stack
				? frame(player, stack, art, partialTick) : null;
		// A pair worn on both hands draws this stack in each hand: a move plays only in the hand that strikes it, and
		// the other hand rests.
		if (frame != null && frame.offHand() != (holder.getMainArm() != arm)) frame = null;
		WeaponArtMotions.Carry carry = holder instanceof Player player && TwoHandLock.locked(player)
				? WeaponArtMotions.carry(stack.getItem()) : null;
		if (carry != null) {
			// Both hands: the carry blends out as a move's weight comes in, and back as it leaves.
			float moving = frame == null ? 0 : frame.weight().at(Mth.clamp(frame.progress(), 0, 1));
			poses.translate(right ? .56F : -.56F, -.52F - equip * (1 - moving) * .6F, -.72F);
			carry(poses, carry, right, 1 - moving);
			if (frame != null) frame.motion().firstPersonOffsets(poses, frame.progress(), right, moving);
			return true;
		}
		if (frame == null) {
			// No move playing: a vanilla swing (a use that swings the arm, such as the Sickle's spin or hook) still shows.
			float swing = holder.getAttackAnim(partialTick);
			float side = right ? 1 : -1;
			if (swing > 0 && holder.swingingArm == (holder.getMainArm() == arm ? net.minecraft.world.InteractionHand.MAIN_HAND
					: net.minecraft.world.InteractionHand.OFF_HAND)) {
				float root = Mth.sqrt(swing);
				poses.translate(side * -.4F * Mth.sin(root * Mth.PI), .2F * Mth.sin(root * Mth.TWO_PI),
						-.2F * Mth.sin(swing * Mth.PI));
			}
			poses.translate(right ? .56F : -.56F, -.52F - equip * .6F, -.72F);
			if (swing > 0) {
				float root = Mth.sqrt(swing);
				poses.mulPose(Axis.YP.rotationDegrees(side * (45 + Mth.sin(swing * swing * Mth.PI) * -20)));
				poses.mulPose(Axis.ZP.rotationDegrees(side * Mth.sin(root * Mth.PI) * -20));
				poses.mulPose(Axis.XP.rotationDegrees(Mth.sin(root * Mth.PI) * -80));
				poses.mulPose(Axis.YP.rotationDegrees(side * -45));
			}
			return true;
		}
		frame.motion().firstPerson(poses, frame.progress(), equip, right, frame.weight());
		return true;
	}

	@Nullable
	private static Frame frame(Player player, ItemStack stack, WeaponArtItem art, float partialTick) {
		WeaponMoveset set = art.moveset(stack);
		WeaponArtClientState.Cue cue = WeaponArtClientState.cue(player);
		if (cue != null) {
			WeaponMove move = set.byId(cue.moveId()).orElse(null);
			WeaponMotion motion = move == null ? null : WeaponArtMotions.get(move.id());
			if (motion != null) {
				double now = AnimationTime.gameTime(player.level(), (double) partialTick);
				float progress = (float) ((now - cue.start()) / move.total());
				HeldMove heavy = set.heavy().orElse(null);
				if (heavy != null && heavy.move() == move) {
					// Let go of a hold: the arms are already part-way up, so the wind-up runs on from there and the pose
					// carries straight from the hold into the strike; a full hold waits at the top.
					progress = fromHold(progress, move, heavy, cue.charge());
					if (progress >= 0 && progress < 1) return new Frame(motion, progress, HELD_WEIGHT);
				} else if (progress >= 0 && progress < 1) {
					return new Frame(motion, progress, weightFor(motion), WeaponArtMotions.offHand(move.id()));
				}
			}
		}
		if (player.isUsingItem() && player.getUseItem() == stack) {
			HeldMove held = (player.isCrouching() ? set.channel() : set.heavy()).orElse(null);
			WeaponMotion motion = held == null ? null : WeaponArtMotions.get(held.move().id());
			if (motion != null) {
				float filled = Math.min(1, (player.getTicksUsingItem() + partialTick) / Math.max(1, held.fullHold()));
				float windup = (float) held.move().windup() / held.move().total();
				return new Frame(motion, windup * filled, HOLD);
			}
		}
		return null;
	}

	/** A cued heavy's progress, its wind-up rescaled to start where a hold of its charge left the arms. */
	private static float fromHold(float progress, WeaponMove move, HeldMove heavy, float charge) {
		float windup = (float) move.windup() / move.total();
		if (progress < 0 || progress >= windup || windup <= 0) return progress;
		float t = Mth.clamp((charge - WeaponArtRules.MIN_CHARGE) / (1 - WeaponArtRules.MIN_CHARGE), 0, 1);
		float held = Mth.lerp(t, heavy.minHold(), heavy.fullHold());
		float from = windup * Math.min(1, held / Math.max(1, heavy.fullHold()));
		return from + (windup - from) * (progress / windup);
	}

	/**
	 * The off arm of a pair worn on both hands holds its copy up as vanilla holds any item (its swing halved, raised a
	 * little); vanilla already did so when the off hand's own (hidden) slot is not empty.
	 */
	private static void holdPair(Player player, HumanoidModel<?> model, boolean right) {
		if (!player.getOffhandItem().isEmpty()) return;
		var offArm = right ? model.leftArm : model.rightArm;
		float crouch = player.isCrouching() ? .4F : 0;
		offArm.xRot = (offArm.xRot - crouch) * .5F + WeaponMotion.HELD_X + crouch;
		offArm.yRot = 0;
	}

	private static void carry(PoseStack poses, WeaponArtMotions.Carry carry, boolean right, float share) {
		if (share <= 0) return;
		float side = right ? 1 : -1;
		poses.translate(side * carry.x() * share, carry.y() * share, carry.z() * share);
		poses.mulPose(Axis.YP.rotation(side * carry.yaw() * share));
		poses.mulPose(Axis.XP.rotation(carry.pitch() * share));
		poses.mulPose(Axis.ZP.rotation(side * carry.roll() * share));
	}

	private static ArmPose mirrored(ArmPose pose, boolean right) {
		float side = right ? 1 : -1;
		return new ArmPose(pose.armXRot(), side * pose.armYRot(), side * pose.armZRot(),
				side * pose.bodyYRot(), pose.weight(), pose.offXRot(), side * pose.offYRot(), side * pose.offZRot());
	}
}

package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.event.LivingStaffMorphClientEvents;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicSlabEntity;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicTideEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.CloudEntityBlood;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffItem;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabRules;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The body behind Animus's stage 3 moves (blood moveset, stage 3), in both views. Gathering a Hematic Tide the caster
 * stoops with the Staff swept low and the free arm back, rocking on the heartbeat, and the release throws the Staff
 * through; holding a Hematic Slab the Staff points down at the slab's foot, the free arm braced; feeding a condensed
 * Blood Cloud the Staff is raised toward it; Blood Binding's heave yanks the Staff back to the hip.
 *
 * <p>Read from what every client sees: the caster's own synced crest, slab and cloud (each carries its caster's entity
 * id), and the heave's cue ({@link #noteHeave}, told by the heave's geometry). Third person is a claiming entry of
 * {@code PlayerAnimationRegistry.THIRD_PERSON}; first person is {@link #firstPerson}, asked by the Staff's hand
 * transform. Each pose blends over the drawn one, so it eases in and out with its move.
 */
public final class AnimusMovesetPlayerPose {
	/** How long the heave's yank holds the arm, and how long it takes to get there. */
	private static final double HEAVE_TICKS = 10.0D;
	private static final double HEAVE_YANK = 3.0D;
	/** The release's throw-through after a crest leaves the feet. */
	private static final double ROLL_THROW_TICKS = 8.0D;
	/** How far to look for the caster's own crest, slab and cloud. */
	private static final double SLAB_REACH = 10.0D;
	private static final double TIDE_REACH = 6.0D;
	private static final double CLOUD_REACH = 24.0D;
	/** When each caster last heaved, by entity id, in game ticks. Render thread only. */
	private static final Map<Integer, Double> HEAVES = new HashMap<>();

	/** Forgets every caster's heave (entity ids are reused in the next world); called on logout. */
	public static void clear() {
		HEAVES.clear();
	}

	/** Which of the moves holds the body, and how far in. */
	private enum Move { TIDE_GATHER, TIDE_THROW, SLAB, CLOUD, HEAVE }

	private record Claim(Move move, double weight, Vec3 toward) {
	}

	private AnimusMovesetPlayerPose() {
	}

	/** The heave's geometry saw a heave by {@code casterId} that began at game time {@code startedAt}. */
	public static void noteHeave(int casterId, double startedAt) {
		if (HEAVES.size() > 64) HEAVES.clear();
		HEAVES.put(casterId, startedAt);
	}

	/** Third person: the claiming move's arms and lean, blended over the pose drawn so far. */
	static boolean apply(Player player, HumanoidModel<?> model, float partial) {
		Optional<Claim> found = claim(player, partial);
		if (found.isEmpty()) return false;
		Claim claim = found.get();
		float w = (float) claim.weight();
		boolean right = player.getMainArm() == HumanoidArm.RIGHT;
		ModelPart staff = right ? model.rightArm : model.leftArm;
		ModelPart free = right ? model.leftArm : model.rightArm;
		float in = right ? -1.0F : 1.0F;
		double time = AnimationTime.gameTime(player.level(), (double) partial);
		float beat = (float) Math.pow(Math.max(0, Math.sin(time * 0.6)), 4);
		switch (claim.move()) {
			case TIDE_GATHER -> {
				// Stooped over the gathering crest, the Staff swept low before the feet, rocking on the heartbeat.
				blend(staff, -0.55F - 0.12F * beat, in * 0.35F, 0.0F, w);
				blend(free, 0.55F, -in * 0.15F, -in * 0.35F, w);
				model.body.xRot = HemoEasing.lerp(model.body.xRot, 0.32F + 0.04F * beat, w);
				model.head.xRot = HemoEasing.lerp(model.head.xRot, model.head.xRot - 0.2F, w);
			}
			case TIDE_THROW -> {
				// The release: the Staff thrown through ahead, the body following it.
				blend(staff, -1.6F, in * 0.1F, 0.0F, w);
				blend(free, 0.7F, 0.0F, -in * 0.25F, w);
				model.body.xRot = HemoEasing.lerp(model.body.xRot, 0.2F, w);
			}
			case SLAB, CLOUD -> {
				// The Staff points down the feeding stream at the slab's foot, or up the thread at the cloud.
				Vec3 to = claim.toward();
				float bodyYaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
				float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)) - bodyYaw;
				float pitch = (float) Math.atan2(to.y, Math.hypot(to.x, to.z));
				blend(staff, -Mth.HALF_PI - pitch, Mth.wrapDegrees(yaw) * Mth.DEG_TO_RAD, 0.0F, w);
				if (claim.move() == Move.SLAB) blend(free, -0.75F - 0.1F * beat, -in * 0.55F, in * 0.1F, w);
				else blend(free, -0.35F, -in * 0.2F, in * 0.3F + 0.05F * beat, w);
			}
			case HEAVE -> {
				// The yank: the Staff hauled back to the hip, the body leaning away from the haul.
				blend(staff, 0.55F, in * 0.2F, -in * 0.15F, w);
				blend(free, -0.9F, -in * 0.4F, 0.0F, w);
				model.body.xRot = HemoEasing.lerp(model.body.xRot, -0.18F, w);
			}
		}
		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
			playerModel.jacket.copyFrom(model.body);
		}
		return true;
	}

	/**
	 * First person: vanilla's held-item transform with the swing, then the claiming move's hold on top, blended. Returns
	 * false, leaving the Staff's own transform, when no Animus move holds the body or this is not the Staff in the main
	 * hand.
	 */
	public static boolean firstPerson(PoseStack poses, Player player, HumanoidArm arm, ItemStack stack, float partial,
			float equipProgress, float swingProgress) {
		if (!(stack.getItem() instanceof LivingStaffItem) || arm != player.getMainArm()) return false;
		Optional<Claim> found = claim(player, partial);
		if (found.isEmpty()) return false;
		Claim claim = found.get();
		float w = (float) claim.weight();
		float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		LivingStaffMorphClientEvents.applyHeldItemTransform(poses, arm, equipProgress, swingProgress);
		switch (claim.move()) {
			case TIDE_GATHER -> {
				poses.translate(side * -0.08F * w, -0.18F * w, -0.05F * w);
				poses.mulPose(Axis.XP.rotationDegrees(-35.0F * w));
			}
			case TIDE_THROW -> {
				poses.translate(0.0F, 0.04F * w, -0.22F * w);
				poses.mulPose(Axis.XP.rotationDegrees(-60.0F * w));
			}
			case SLAB -> {
				poses.translate(side * -0.06F * w, -0.06F * w, -0.12F * w);
				poses.mulPose(Axis.XP.rotationDegrees(-48.0F * w));
			}
			case CLOUD -> {
				poses.translate(side * -0.05F * w, 0.1F * w, -0.08F * w);
				poses.mulPose(Axis.XP.rotationDegrees(-18.0F * w));
			}
			case HEAVE -> {
				poses.translate(side * 0.04F * w, -0.08F * w, 0.16F * w);
				poses.mulPose(Axis.XP.rotationDegrees(22.0F * w));
			}
		}
		poses.mulPose(Axis.ZP.rotationDegrees(side * 6.0F * w));
		return true;
	}

	/** The move holding {@code player}'s body now, if any: the heave first, then the slab, the crest, the cloud. */
	private static Optional<Claim> claim(Player player, float partial) {
		double time = AnimationTime.gameTime(player.level(), (double) partial);
		Double heaved = HEAVES.get(player.getId());
		if (heaved != null) {
			double since = time - heaved;
			if (since >= 0 && since < HEAVE_TICKS) {
				double weight = since < HEAVE_YANK ? HemoEasing.easeOutCubic(since / HEAVE_YANK)
						: 1 - HemoEasing.smoothstep((since - HEAVE_YANK) / (HEAVE_TICKS - HEAVE_YANK));
				return Optional.of(new Claim(Move.HEAVE, weight, Vec3.ZERO));
			}
			if (since >= HEAVE_TICKS) HEAVES.remove(player.getId());
		}
		Vec3 eye = player.getEyePosition(partial);
		for (HematicSlabEntity slab : player.level().getEntitiesOfClass(HematicSlabEntity.class,
				player.getBoundingBox().inflate(SLAB_REACH), slab -> slab.ownerId() == player.getId() && slab.standing())) {
			double weight = slab.phase() == HematicSlabRules.Phase.RAISE
					? HemoEasing.smoothstep((slab.phaseAge() + partial) / 3.0D) : 1.0D;
			return Optional.of(new Claim(Move.SLAB, weight, slab.getPosition(partial).add(0, 0.2, 0).subtract(eye)));
		}
		for (HematicTideEntity crest : player.level().getEntitiesOfClass(HematicTideEntity.class,
				player.getBoundingBox().inflate(TIDE_REACH), crest -> crest.ownerId() == player.getId())) {
			double age = crest.phaseAge() + partial;
			if (crest.phase() == HematicTideEntity.Phase.GATHER) {
				return Optional.of(new Claim(Move.TIDE_GATHER, HemoEasing.smoothstep(age / 4.0D), Vec3.ZERO));
			}
			if (crest.phase() == HematicTideEntity.Phase.ROLL && age < ROLL_THROW_TICKS) {
				double weight = age < 2 ? 1 : 1 - HemoEasing.smoothstep((age - 2) / (ROLL_THROW_TICKS - 2));
				return Optional.of(new Claim(Move.TIDE_THROW, weight, Vec3.ZERO));
			}
		}
		for (CloudEntityBlood cloud : player.level().getEntitiesOfClass(CloudEntityBlood.class,
				player.getBoundingBox().inflate(CLOUD_REACH), cloud -> cloud.condensed() && !cloud.bursting()
						&& cloud.condenserId() == player.getId())) {
			double weight = HemoEasing.smoothstep(Math.min(1.0D, (cloud.fedTicks() + partial) / 4.0D));
			return Optional.of(new Claim(Move.CLOUD, weight, cloud.getPosition(partial).subtract(eye)));
		}
		return Optional.empty();
	}

	private static void blend(ModelPart part, float x, float y, float z, float weight) {
		part.xRot = HemoEasing.lerp(part.xRot, x, weight);
		part.yRot = HemoEasing.lerp(part.yRot, y, weight);
		part.zRot = HemoEasing.lerp(part.zRot, z, weight);
	}
}

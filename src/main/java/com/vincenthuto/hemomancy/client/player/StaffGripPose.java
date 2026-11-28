package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.event.LivingStaffMorphClientEvents;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffItem;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * How the Living Staff is held in the open grip (blood moveset, stage 1), so the grip reads at a glance in both views.
 * The weapon grip is the plain held weapon. In the open grip the Staff stands upright before the chest and the free
 * hand opens: at rest it hangs a little raised and turned out, and while a verb is channelled it reaches along the
 * look, palm to the work. A grip change blends over {@link #BLEND_TICKS} game ticks, so a flip mid-blend turns back
 * smoothly. Onlookers read the grip their server sent through {@link Moveset#grip}.
 *
 * <p>Third person is a claiming entry of {@code PlayerAnimationRegistry.THIRD_PERSON}; first person is the Staff's
 * {@link #EXTENSIONS} hand transform, which {@code HeldWeaponPose} also asks so conjure visuals stay on the Staff.
 */
public final class StaffGripPose {
	static final float BLEND_TICKS = 6.0F;
	/** The holding arm raised forward so the Staff stands upright before the chest, and turned in toward the middle. */
	private static final float STAFF_ARM_X = -1.1F;
	private static final float STAFF_ARM_IN = 0.35F;
	/** The open hand at rest: a little raised, turned in, the elbow out. */
	private static final float OPEN_REST_X = -0.45F;
	private static final float OPEN_REST_IN = 0.2F;
	private static final float OPEN_REST_OUT = 0.15F;
	/** The open hand while a verb is channelled: along the look, a little in toward the middle. */
	private static final float OPEN_REACH_IN = 0.1F;
	/** First person: the Staff drawn nearer the middle, higher, leaned in and stood up. */
	private static final float FIRST_IN = 0.12F;
	private static final float FIRST_UP = 0.08F;
	private static final float FIRST_LEAN_DEGREES = 10.0F;
	private static final float FIRST_STAND_DEGREES = 14.0F;
	private static final float FIRST_CHANNEL_PUSH = 0.05F;

	/** The grip each drawn player was last seen in, and when that began. Render thread only. */
	private record Change(boolean open, double at) {
	}

	private static final Map<Player, Change> CHANGES = new WeakHashMap<>();

	/** The Staff's first-person hand transform: the open grip's hold, or vanilla's in the weapon grip. */
	public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
		@Override
		public boolean applyForgeHandTransform(PoseStack poses, LocalPlayer player, HumanoidArm arm, ItemStack stack,
				float partialTick, float equipProgress, float swingProgress) {
			return applyFirstPerson(poses, player, arm, stack, partialTick, equipProgress, swingProgress);
		}
	};

	private StaffGripPose() {
	}

	/**
	 * How far into the open grip {@code player} is drawn this frame, from 0 (weapon grip) to 1 (open grip), eased
	 * across a change of grip.
	 */
	public static float openness(Player player, float partial) {
		if (!Moveset.focused(player)) {
			CHANGES.remove(player);
			return 0.0F;
		}
		boolean open = Moveset.openGrip(player);
		double now = AnimationTime.gameTime(player.level(), (double) partial);
		Change change = CHANGES.get(player);
		if (change == null) {
			// First seen: already in its grip, no blend in.
			CHANGES.put(player, new Change(open, now - BLEND_TICKS));
			return open ? 1.0F : 0.0F;
		}
		if (change.open() != open) {
			// Turned back mid-blend: start the new blend where the old one had got to.
			double done = HemoEasing.clamp01((now - change.at()) / BLEND_TICKS);
			change = new Change(open, now - (1.0D - done) * BLEND_TICKS);
			CHANGES.put(player, change);
		}
		float eased = HemoEasing.smoothstep((float) HemoEasing.clamp01((now - change.at()) / BLEND_TICKS));
		return open ? eased : 1.0F - eased;
	}

	/** Third person: the open grip's arms, blended over the pose drawn so far. Claims the frame while it shows. */
	static boolean apply(Player player, HumanoidModel<?> model, float partial) {
		float open = openness(player, partial);
		if (open <= 0.001F) return false;
		boolean right = player.getMainArm() == HumanoidArm.RIGHT;
		ModelPart staffArm = right ? model.rightArm : model.leftArm;
		ModelPart openArm = right ? model.leftArm : model.rightArm;
		// The staff arm's turn toward the body's middle; the open arm's is the other way.
		float in = right ? -1.0F : 1.0F;
		blend(staffArm, STAFF_ARM_X, in * STAFF_ARM_IN, 0.0F, open);
		if (player.isUsingItem()) {
			blend(openArm, -Mth.HALF_PI + model.head.xRot, model.head.yRot - in * OPEN_REACH_IN, 0.0F, open);
		} else {
			blend(openArm, OPEN_REST_X, -in * OPEN_REST_IN, in * OPEN_REST_OUT, open);
		}
		if (model instanceof PlayerModel<?> playerModel) {
			playerModel.rightSleeve.copyFrom(model.rightArm);
			playerModel.leftSleeve.copyFrom(model.leftArm);
		}
		return true;
	}

	/**
	 * First person: vanilla's held-item transform with the swing, then the open grip's hold on top, blended. Returns
	 * false, leaving vanilla's own transform (and its bow draw while a heavy is held), when the Staff is fully in the
	 * weapon grip or this is not the Staff in the main hand.
	 */
	public static boolean applyFirstPerson(PoseStack poses, Player player, HumanoidArm arm, ItemStack stack, float partial,
			float equipProgress, float swingProgress) {
		if (!(stack.getItem() instanceof LivingStaffItem) || arm != player.getMainArm()) return false;
		// An Animus stage 3 move holds the Staff its own way: low over a gathering crest, down a slab's stream, up a cloud's
		// thread, back to the hip in a heave.
		if (AnimusMovesetPlayerPose.firstPerson(poses, player, arm, stack, partial, equipProgress, swingProgress)) return true;
		float open = openness(player, partial);
		// The weapon grip is vanilla's hold, except while a needle flick snaps the Staff forward (blood moveset, stage 3).
		if (open <= 0.001F) return FerricMovesetPlayerPose.firstPerson(poses, player, arm, stack, partial, equipProgress, swingProgress)
				// Ductilis (blood moveset, stage 3): swept low on the run, thrust at the Current's root, lifted under the Command's bar.
				|| DuctilisMovesetPlayerPose.firstPerson(poses, player, arm, stack, partial, equipProgress, swingProgress)
				|| MortemMovesetPlayerPose.firstPerson(poses, player, arm, stack, partial, equipProgress, swingProgress)
				// ... or while a slipped blow tucks it aside, or a shade step dips it (Tenebris, stage 3).
				|| TenebrisMovesetPlayerPose.firstPerson(poses, player, arm, stack, partial, equipProgress, swingProgress);
		float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		LivingStaffMorphClientEvents.applyHeldItemTransform(poses, arm, equipProgress, swingProgress);
		poses.translate(side * -FIRST_IN * open, FIRST_UP * open, player.isUsingItem() ? -FIRST_CHANNEL_PUSH * open : 0.0F);
		poses.mulPose(Axis.ZP.rotationDegrees(side * FIRST_LEAN_DEGREES * open));
		poses.mulPose(Axis.XP.rotationDegrees(-FIRST_STAND_DEGREES * open));
		return true;
	}

	private static void blend(ModelPart part, float x, float y, float z, float weight) {
		part.xRot = HemoEasing.lerp(part.xRot, x, weight);
		part.yRot = HemoEasing.lerp(part.yRot, y, weight);
		part.zRot = HemoEasing.lerp(part.zRot, z, weight);
	}
}

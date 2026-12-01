package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.SanguisLanceaItem;
import com.vincenthuto.hemomancy.common.item.unstained.tool.AnnettasSanguisLanceaItem;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.IN;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.LINEAR;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SHARP;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;

/**
 * Keyframed attack strokes for the Living Arsenal, authored for the right hand and mirrored for the left.
 *
 * <p>Third person: arm pitch is absolute (negative raises the arm forward); arm yaw is positive inward across
 * the body; arm roll is positive outward; torso twist is positive with the weapon shoulder drawn back, matching
 * vanilla's attack wind-up. First person follows vanilla's hand transform: a stroke's {@code plane} yaws the
 * frame in which pitch swings the weapon (0 chops straight down, about 45 degrees cuts diagonally like vanilla,
 * near 90 degrees sweeps across the screen); negative pitch drives the weapon forward and down.
 */
public final class LivingWeaponPlayerPose {
	private static final float HELD_X = WeaponMotion.HELD_X;
	private static final SwingCurve WEIGHT = SwingCurve.from(0).to(.08F, 1, OUT).to(.88F, 1, LINEAR)
			.to(1, 0, SMOOTH).build();

	public enum Stroke {
		/**
		 * Ferric axe: lift, hang, an accelerating chop that bites, a wrench to pull it free. No item maps to it since the
		 * Living Axe swings through weapon arts; {@code LivingAxeMotions} plays it as the tame forehand chop.
		 */
		AXE(WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(.30F, -2.75F, SMOOTH).to(.36F, -2.88F, OUT).to(.46F, .45F, IN)
						.to(.54F, .36F, OUT).to(.64F, .05F, SMOOTH).to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(.30F, -.16F, SMOOTH).to(.46F, .24F, IN).to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(.30F, .22F, SMOOTH).to(.46F, .08F, IN).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(.36F, .30F, SMOOTH).to(.46F, -.18F, IN).to(.54F, -.14F, OUT)
						.to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(.30F, -.50F, SMOOTH).to(.46F, .35F, IN).to(1, 0, SMOOTH).build())
				.plane(.20F)
				.y(SwingCurve.from(0).to(.30F, .26F, SMOOTH).to(.36F, .30F, OUT).to(.46F, -.30F, IN)
						.to(.54F, -.26F, OUT).to(.64F, -.16F, SMOOTH).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(.36F, .06F, SMOOTH).to(.46F, -.22F, IN).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(.36F, -.10F, SMOOTH).to(.46F, -.16F, IN).to(1, 0, SMOOTH).build())
				.pitch(SwingCurve.from(0).to(.30F, .50F, SMOOTH).to(.36F, .60F, OUT).to(.46F, -1.15F, IN)
						.to(.54F, -1.02F, OUT).to(.64F, -.80F, SMOOTH).to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(.36F, -.12F, SMOOTH).to(.46F, .18F, IN).to(1, 0, SMOOTH).build())
				.jolt(.46F).build(), .46F),

		/** Sanguis Lancea: raised overhand, then a heavy downward-forward drive. */
		LANCEA(WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(.24F, -2.60F, SMOOTH).to(.42F, -1.30F, IN).to(.54F, -1.20F, OUT)
						.to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(.24F, -.12F, SMOOTH).to(.42F, .16F, IN).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(.24F, .32F, SMOOTH).to(.42F, -.26F, IN).to(.54F, -.22F, OUT)
						.to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(.24F, -.60F, SMOOTH).to(.42F, .30F, IN).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(.24F, .30F, SMOOTH).to(.42F, -.04F, IN).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(.24F, .15F, SMOOTH).to(.42F, -.55F, IN).to(.54F, -.50F, OUT)
						.to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(.42F, -.14F, IN).to(1, 0, SMOOTH).build())
				.pitch(SwingCurve.from(0).to(.24F, .30F, SMOOTH).to(.42F, -.35F, IN).to(.54F, -.30F, OUT)
						.to(1, 0, SMOOTH).build()).build(), .42F);

		private final WeaponMotion motion;
		/** Progress at which the stroke visibly lands. */
		public final float contact;

		/** The keyframes; the Living Axe's tame chop is built from the AXE stroke's (it swings through weapon arts now). */
		public WeaponMotion motion() {
			return motion;
		}

		Stroke(WeaponMotion motion, float contact) {
			this.motion = motion;
			this.contact = contact;
		}
	}

	private LivingWeaponPlayerPose() { }

	/** The stroke for a Living Arsenal weapon, or null for items without one. */
	@Nullable
	public static Stroke stroke(Item item, int combo) {
		if (item instanceof SanguisLanceaItem || item instanceof AnnettasSanguisLanceaItem) return Stroke.LANCEA;
		return null;
	}

	/** First-person hand transform for a Living Arsenal weapon; false leaves any other item to vanilla. */
	public static boolean applyFirstPerson(PoseStack poses, LivingEntity holder, HumanoidArm arm, ItemStack stack,
			float equip, float swing) {
		Stroke stroke = stroke(stack.getItem(), SwingComboTracker.strike(holder, arm, swing));
		if (stroke == null) return false;
		firstPerson(poses, stroke, swing, equip, arm == HumanoidArm.RIGHT);
		return true;
	}

	public static UnstainedWeaponPlayerPose.ArmPose thirdPerson(Stroke stroke, float progress, boolean rightHanded) {
		return stroke.motion.thirdPerson(progress, rightHanded, WEIGHT);
	}

	public static void firstPerson(PoseStack poses, Stroke stroke, float progress, float equip, boolean rightHanded) {
		stroke.motion.firstPerson(poses, progress, equip, rightHanded, WEIGHT);
	}
}

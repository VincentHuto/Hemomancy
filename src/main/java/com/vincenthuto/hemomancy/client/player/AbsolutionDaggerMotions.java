package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.player.SwingCurve.Ease;
import com.vincenthuto.hemomancy.common.item.unstained.tool.AbsolutionDaggerArtRules;
import net.minecraft.util.Mth;

/**
 * How the Absolution Dagger's thrust looks (weapon arts stage 3, 2026-12-04; the old stroke's keyframes unchanged): a
 * low coil, then an accelerating upward thrust under the guard that twists in the gap. Authored for the right hand and
 * mirrored for the left. First person is drawn whole ({@link WeaponMotion.FirstPerson}): the twist turns the blade
 * about its own axis, which the standard channels cannot express.
 */
public final class AbsolutionDaggerMotions {
	/** Swing progress at which the thrust visibly lands; the move's strike opens at its wind-up's end, the same beat. */
	public static final float DAGGER_CONTACT = .34F;

	// Coil .00-.18, thrust .18-.34, twist .34-.48, recover .48-1.
	private static final SwingCurve ARM_X = SwingCurve.from(WeaponMotion.HELD_X).to(.18F, .30F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, -1.12F, Ease.IN).to(.48F, -1.06F, Ease.OUT).to(1, WeaponMotion.HELD_X, Ease.SMOOTH).build();
	private static final SwingCurve ARM_Y = SwingCurve.from(0).to(.18F, .26F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, .08F, Ease.IN).to(.48F, .10F, Ease.OUT).to(1, 0, Ease.SMOOTH).build();
	private static final SwingCurve ARM_Z = SwingCurve.from(0).to(.18F, -.10F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, -.20F, Ease.IN).to(.48F, -.24F, Ease.OUT).to(1, 0, Ease.SMOOTH).build();
	private static final SwingCurve BODY = SwingCurve.from(0).to(.18F, .16F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, -.12F, Ease.IN).to(.48F, -.10F, Ease.OUT).to(1, 0, Ease.SMOOTH).build();
	// The free hand rises as a guard during the coil, then chambers back as the body turns into the thrust.
	private static final SwingCurve OFF_X = SwingCurve.from(0).to(.18F, -.62F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, .28F, Ease.IN).to(.48F, .22F, Ease.OUT).to(1, 0, Ease.SMOOTH).build();
	private static final SwingCurve OFF_Y = SwingCurve.from(0).to(.18F, .32F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, 0, Ease.IN).to(1, 0, Ease.SMOOTH).build();

	private static final SwingCurve FP_X = SwingCurve.from(0).to(.18F, .06F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, -.32F, Ease.IN).to(.48F, -.30F, Ease.OUT).to(1, 0, Ease.SMOOTH).build();
	private static final SwingCurve FP_Y = SwingCurve.from(0).to(.18F, -.36F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, .34F, Ease.IN).to(.48F, .32F, Ease.OUT).to(1, 0, Ease.SMOOTH).build();
	private static final SwingCurve FP_Z = SwingCurve.from(0).to(.18F, .06F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, -.18F, Ease.IN).to(.48F, -.22F, Ease.OUT).to(1, 0, Ease.SMOOTH).build();
	private static final SwingCurve FP_PITCH = SwingCurve.from(0).to(.18F, -1.95F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, -.70F, Ease.IN).to(.48F, -.74F, Ease.OUT).to(1, 0, Ease.SMOOTH).build();
	private static final SwingCurve FP_ROLL = SwingCurve.from(0).to(.18F, -.20F, Ease.SMOOTH)
			.to(DAGGER_CONTACT, .52F, Ease.IN).to(.48F, .56F, Ease.OUT).to(1, 0, Ease.SMOOTH).build();
	// Once the point is in, the blade turns about its own axis: the chink is pried, not just pierced.
	private static final SwingCurve FP_TWIST = SwingCurve.from(0).to(DAGGER_CONTACT, 0, Ease.LINEAR)
			.to(.48F, .55F, Ease.OUT).to(.62F, .45F, Ease.SMOOTH).to(1, 0, Ease.SMOOTH).build();
	private static final SwingCurve FP_WEIGHT = SwingCurve.from(0).to(.08F, 1, Ease.OUT)
			.to(.90F, 1, Ease.LINEAR).to(1, 0, Ease.SMOOTH).build();

	public static final WeaponMotion MOTION = WeaponMotion.builder().armX(ARM_X).armY(ARM_Y).armZ(ARM_Z).twist(BODY)
			.offX(OFF_X).offY(OFF_Y).blend(FP_WEIGHT).firstPerson(AbsolutionDaggerMotions::firstPerson).build();

	private AbsolutionDaggerMotions() {
	}

	public static void register() {
		WeaponArtMotions.register(AbsolutionDaggerArtRules.THRUST.id(), MOTION);
	}

	private static void firstPerson(PoseStack poses, float progress, float equip, boolean rightHanded) {
		float p = Mth.clamp(progress, 0, 1);
		WeaponMotion.rest(poses, equip * (1 - FP_WEIGHT.at(p)), rightHanded);
		float side = rightHanded ? 1 : -1;
		poses.translate(side * FP_X.at(p), FP_Y.at(p), FP_Z.at(p));
		// Rotate around the authored model's grip so the blade leads the rising cut.
		poses.translate(side * .10F, -.185F, -.16F);
		poses.mulPose(Axis.XP.rotation(FP_PITCH.at(p)));
		poses.mulPose(Axis.ZP.rotation(side * FP_ROLL.at(p)));
		poses.mulPose(Axis.YP.rotation(side * FP_TWIST.at(p)));
		poses.translate(-side * .10F, .185F, .16F);
	}
}

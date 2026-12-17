package com.vincenthuto.hemomancy.client.player;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.IN;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SHARP;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingHarpoonArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;

/**
 * How the Living Harpoon's four light strokes look (2026-12-10). It rests in a whaler's carry, the point raised ahead,
 * the weapon hand low at the hip on the rear whipping and the free hand forward on the shaft ({@link #CARRY_X} and the
 * rest). Every stroke has its own gather before it and its own follow-through after: the jab is a short snap off the
 * barbs that recoils with a bounce; the drive gathers the shaft up to the shoulder and throws the body in behind it; the
 * gaff hook reaches high and wide and drags the barbs back down across the body; and the butt sweep turns the shaft so
 * the carved whale swings round low in front, the free hand pushing it through.
 */
public final class LivingHarpoonMotions {
	/** The carry, third person (raw angles, right-handed): the weapon arm low and a little across, the free arm forward. */
	public static final float CARRY_X = -.40F, CARRY_Y = .80F, CARRY_OFF_X = -.95F, CARRY_OFF_Y = .34F;
	/**
	 * The carry, first person: the hand's offset (blocks) and turn (radians: yaw, pitch, roll). The two-handed spear
	 * family's own (the People's Steeple's and the Living Spear's, the owner's ruling of 2026-12-11): the weapon hand low
	 * at the right, the shaft laid across the view up toward the left, the head left of the crosshair at about its height
	 * with the beard hanging below the shaft, as the third-person carry holds it across the body with the point to the
	 * left. The harpoon's first-person frame is the Spear's; its carry is the Spear's (-.32, .10, -.20; 0, -.72, .82)
	 * stood a little more upright and nearer the eye, so the longer weapon's bearded head sits up in the upper left at
	 * about a fifth larger, the flat of the blade toward the eye, clear of the crosshair.
	 */
	public static final float CARRY_FP_X = -.30F, CARRY_FP_Y = .14F, CARRY_FP_Z = -.10F, CARRY_FP_YAW = 0F,
			CARRY_FP_PITCH = -.55F, CARRY_FP_ROLL = .80F;
	/** First person, the point held level down the look between the gather and the strike. */
	private static final float LEVEL_PITCH = -1.30F;

	private LivingHarpoonMotions() {
	}

	private static float contact(WeaponMove move) {
		return (float) move.windup() / move.total();
	}

	private static float strikeEnd(WeaponMove move) {
		return (float) (move.windup() + move.strike()) / move.total();
	}

	public static void register() {
		WeaponArtMotions.register(LivingHarpoonArtRules.JAB.id(), jab(LivingHarpoonArtRules.JAB));
		WeaponArtMotions.register(LivingHarpoonArtRules.DRIVE.id(), drive(LivingHarpoonArtRules.DRIVE));
		WeaponArtMotions.register(LivingHarpoonArtRules.GAFF_HOOK.id(), gaff(LivingHarpoonArtRules.GAFF_HOOK));
		WeaponArtMotions.register(LivingHarpoonArtRules.BUTT_SWEEP.id(), buttSweep(LivingHarpoonArtRules.BUTT_SWEEP));
	}

	/** A short snap off the barbs: a small cock of the wrist, out fast at half reach, a recoil that bounces once. */
	private static WeaponMotion jab(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), cock = c * .55F, recoil = Math.min(1, e + .14F),
				bounce = Math.min(1, e + .30F);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(CARRY_X).to(cock, .10F, SMOOTH).to(e, -.52F, IN).to(recoil, -.30F, OUT)
						.to(bounce, -.38F, SMOOTH).to(1, CARRY_X, SMOOTH).build())
				.armY(SwingCurve.from(CARRY_Y).to(cock, CARRY_Y + .06F, SMOOTH).to(e, .08F, IN).to(recoil, .16F, OUT)
						.to(1, CARRY_Y, SMOOTH).build())
				.offX(SwingCurve.from(CARRY_OFF_X).to(cock, CARRY_OFF_X + .20F, SMOOTH).to(e, -1.30F, IN)
						.to(recoil, -1.12F, OUT).to(1, CARRY_OFF_X, SMOOTH).build())
				.offY(SwingCurve.from(CARRY_OFF_Y).to(e, .52F, IN).to(1, CARRY_OFF_Y, SMOOTH).build())
				.twist(SwingCurve.from(0).to(cock, .10F, SMOOTH).to(e, -.14F, IN).to(recoil, -.08F, OUT).to(1, 0, SMOOTH)
						.build())
				.pitch(SwingCurve.from(LEVEL_PITCH).to(cock, LEVEL_PITCH + .10F, SMOOTH).to(e, LEVEL_PITCH - .08F, IN)
						.to(1, LEVEL_PITCH, SMOOTH).build())
				.roll(SwingCurve.from(0).to(e, -.08F, IN).to(recoil, -.04F, OUT).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(-.10F).to(cock, -.06F, SMOOTH).to(e, -.18F, IN).to(1, -.10F, SMOOTH).build())
				.y(SwingCurve.from(0).to(cock, -.03F, SMOOTH).to(e, .03F, IN).to(bounce, .01F, SMOOTH).to(1, 0, SMOOTH)
						.build())
				.z(SwingCurve.from(.04F).to(cock, .16F, SMOOTH).to(e, -.38F, IN).to(recoil, -.22F, OUT)
						.to(bounce, -.28F, SMOOTH).to(1, .04F, SMOOTH).build())
				.jolt(e)
				.build();
	}

	/**
	 * The full drive: the shaft gathered back and up to the shoulder with the weapon side turned away, then the body
	 * thrown in behind it as it goes down the look, a held beat at full stretch, and a slow draw back to the carry.
	 */
	private static WeaponMotion drive(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), gather = c * .7F, held = Math.min(1, e + .16F);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(CARRY_X).to(gather, .42F, SMOOTH).to(c, .36F, OUT).to(e, -.58F, IN)
						.to(held, -.52F, OUT).to(1, CARRY_X, SMOOTH).build())
				.armY(SwingCurve.from(CARRY_Y).to(gather, -.22F, SMOOTH).to(e, .12F, IN).to(held, .10F, OUT)
						.to(1, CARRY_Y, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(gather, .26F, SMOOTH).to(e, -.06F, IN).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(CARRY_OFF_X).to(gather, -.45F, SMOOTH).to(e, -1.45F, IN).to(held, -1.38F, OUT)
						.to(1, CARRY_OFF_X, SMOOTH).build())
				.offY(SwingCurve.from(CARRY_OFF_Y).to(gather, .10F, SMOOTH).to(e, .66F, IN).to(1, CARRY_OFF_Y, SMOOTH).build())
				.twist(SwingCurve.from(0).to(gather, .46F, SMOOTH).to(e, -.42F, IN).to(held, -.36F, OUT).to(1, 0, SMOOTH)
						.build())
				.pitch(SwingCurve.from(LEVEL_PITCH).to(gather, LEVEL_PITCH + .22F, SMOOTH).to(e, LEVEL_PITCH - .06F, IN)
						.to(1, LEVEL_PITCH, SMOOTH).build())
				.roll(SwingCurve.from(0).to(gather, .18F, SMOOTH).to(e, -.12F, IN).to(held, -.10F, OUT).to(1, 0, SMOOTH)
						.build())
				.x(SwingCurve.from(-.10F).to(gather, .04F, SMOOTH).to(e, -.22F, IN).to(1, -.10F, SMOOTH).build())
				.y(SwingCurve.from(0).to(gather, .10F, SMOOTH).to(e, .02F, IN).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(.04F).to(gather, .34F, SMOOTH).to(e, -.62F, IN).to(held, -.56F, OUT).to(1, .04F, SMOOTH)
						.build())
				.jolt(e)
				.build();
	}

	/**
	 * The gaff hook: reached high and out to the weapon side, the barbs set, then dragged hard back down and across to the
	 * off hip, the body turning into the pull; the follow-through carries the point low before it rises to the carry.
	 */
	private static WeaponMotion gaff(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), reach = c * .8F, drag = Math.min(1, e + .14F);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(CARRY_X).to(reach, -1.32F, SMOOTH).to(c, -1.38F, OUT).to(e, .48F, SHARP)
						.to(drag, .58F, OUT).to(1, CARRY_X, SMOOTH).build())
				.armY(SwingCurve.from(CARRY_Y).to(reach, -.36F, SMOOTH).to(e, .62F, SHARP).to(drag, .78F, OUT)
						.to(1, CARRY_Y, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(reach, -.20F, SMOOTH).to(e, .12F, SHARP).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(CARRY_OFF_X).to(reach, -1.75F, SMOOTH).to(e, -.55F, SHARP).to(drag, -.40F, OUT)
						.to(1, CARRY_OFF_X, SMOOTH).build())
				.offY(SwingCurve.from(CARRY_OFF_Y).to(reach, .05F, SMOOTH).to(e, .55F, SHARP).to(1, CARRY_OFF_Y, SMOOTH).build())
				.twist(SwingCurve.from(0).to(reach, -.30F, SMOOTH).to(e, .36F, SHARP).to(drag, .42F, OUT).to(1, 0, SMOOTH)
						.build())
				.plane(.55F)
				// First person the drag ends with the barbs low in the middle of the view, not under the screen.
				.pitch(SwingCurve.from(LEVEL_PITCH).to(reach, -.30F, SMOOTH).to(c, -.24F, OUT).to(e, -1.45F, SHARP)
						.to(drag, -1.60F, OUT).to(1, LEVEL_PITCH, SMOOTH).build())
				.x(SwingCurve.from(-.10F).to(reach, .10F, SMOOTH).to(e, -.20F, SHARP).to(drag, -.26F, OUT)
						.to(1, -.10F, SMOOTH).build())
				.y(SwingCurve.from(0).to(reach, .16F, SMOOTH).to(e, .10F, SHARP).to(drag, .06F, OUT).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(.04F).to(reach, -.20F, SMOOTH).to(e, .14F, SHARP).to(drag, .20F, OUT).to(1, .04F, SMOOTH)
						.build())
				.jolt(c + (e - c) * .3F)
				.build();
	}

	/**
	 * The butt sweep: the shaft slid back through the hands and turned, so the carved whale at its foot swings round low
	 * across the front from the weapon side, the free hand driving it, the point riding up behind the shoulder; it
	 * carries on past the far side before the shaft is turned back to the carry.
	 */
	private static WeaponMotion buttSweep(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), turn = c * .75F, past = Math.min(1, e + .18F);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(CARRY_X).to(turn, -1.62F, SMOOTH).to(c, -1.70F, OUT).to(e, -1.78F, SHARP)
						.to(past, -1.62F, OUT).to(1, CARRY_X, SMOOTH).build())
				.armY(SwingCurve.from(CARRY_Y).to(turn, -.50F, SMOOTH).to(e, .95F, SHARP).to(past, 1.10F, OUT)
						.to(1, CARRY_Y, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(turn, .30F, SMOOTH).to(e, -.10F, SHARP).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(CARRY_OFF_X).to(turn, -.55F, SMOOTH).to(e, -1.30F, SHARP).to(past, -1.20F, OUT)
						.to(1, CARRY_OFF_X, SMOOTH).build())
				.offY(SwingCurve.from(CARRY_OFF_Y).to(turn, -.20F, SMOOTH).to(e, .95F, SHARP).to(past, 1.05F, OUT)
						.to(1, CARRY_OFF_Y, SMOOTH).build())
				.twist(SwingCurve.from(0).to(turn, .60F, SMOOTH).to(e, -.55F, SHARP).to(past, -.66F, OUT).to(1, 0, SMOOTH)
						.build())
				.plane(-1.40F)
				// First person the whole sweep rides a quarter block higher than the stroke it was cut from, and the whale
				// finishes pointed lower, so the carved butt crosses the lower view instead of passing under the screen.
				.pitch(SwingCurve.from(LEVEL_PITCH).to(turn, 1.15F, SMOOTH).to(c, 1.25F, OUT).to(e, -.85F, SHARP)
						.to(past, -1.15F, OUT).to(1, LEVEL_PITCH, SMOOTH).build())
				.roll(SwingCurve.from(0).to(turn, 1.25F, SMOOTH).to(e, 1.40F, SHARP).to(past, 1.30F, OUT).to(1, 0, SMOOTH)
						.build())
				.x(SwingCurve.from(-.10F).to(turn, .18F, SMOOTH).to(e, -.36F, SHARP).to(past, -.44F, OUT)
						.to(1, -.10F, SMOOTH).build())
				.y(SwingCurve.from(0).to(turn, .16F, SMOOTH).to(e, .22F, SHARP).to(past, .20F, OUT).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(.04F).to(turn, .10F, SMOOTH).to(e, -.08F, SHARP).to(1, .04F, SMOOTH).build())
				.jolt(c + (e - c) * .5F)
				.build();
	}
}

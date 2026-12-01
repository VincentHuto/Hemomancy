package com.vincenthuto.hemomancy.client.player;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.IN;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SHARP;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;
import static com.vincenthuto.hemomancy.client.player.WeaponMotion.HELD_X;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingTorchArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;

/**
 * How the Living Torch's moves look. The jab is the old Flammeus torch stroke: a short draw, a lunging jab of the crown
 * down the look, and a flick of the crown as the flame flares, timed so it lands on the move's first strike tick. The
 * swung brand answers it: cocked out at shoulder height on the weapon side, carried flat across the front, and flicked
 * up at the end of the cut. The breath (use) keeps its own pose in {@code LivingTorchPlayerPose}.
 */
public final class LivingTorchMotions {
	private LivingTorchMotions() {
	}

	private static float contact(WeaponMove move) {
		return (float) move.windup() / move.total();
	}

	private static float strikeEnd(WeaponMove move) {
		return (float) (move.windup() + move.strike()) / move.total();
	}

	public static void register() {
		WeaponArtMotions.register(LivingTorchArtRules.JAB.id(), jab(LivingTorchArtRules.JAB));
		WeaponArtMotions.register(LivingTorchArtRules.BRAND_SWING.id(), brand(LivingTorchArtRules.BRAND_SWING));
	}

	/** The old torch stroke, keyed to the move: drawn back at {@code draw}, out at contact, held a beat as it flares. */
	private static WeaponMotion jab(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), draw = c * .55F, held = Math.min(e, c + .12F);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(draw, -.55F, SMOOTH).to(c, -1.55F, IN).to(held, -1.70F, OUT)
						.to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(draw, -.08F, SMOOTH).to(c, .10F, IN).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(draw, .18F, SMOOTH).to(c, -.14F, IN).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(draw, -.25F, SMOOTH).to(c, .20F, IN).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(draw, .12F, SMOOTH).to(c, -.45F, IN).to(held, -.40F, OUT)
						.to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(draw, -.06F, SMOOTH).to(c, .04F, IN).to(held, .10F, OUT)
						.to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(c, -.14F, IN).to(1, 0, SMOOTH).build())
				.pitch(SwingCurve.from(0).to(draw, .15F, SMOOTH).to(c, -.25F, IN).to(held, .10F, OUT)
						.to(1, 0, SMOOTH).build())
				.build();
	}

	/** The swung brand: out at the weapon side, a flat forehand across the front, the crown flicked up as it passes. */
	private static WeaponMotion brand(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), coil = c * .8F, flick = Math.min(1, e + .10F);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(coil, -1.55F, SMOOTH).to(c, -1.60F, OUT).to(e, -1.25F, SHARP)
						.to(flick, -1.35F, OUT).to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(coil, -.60F, SMOOTH).to(e, .70F, SHARP).to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(coil, .25F, SMOOTH).to(e, -.08F, SHARP).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(coil, .38F, SMOOTH).to(e, -.40F, SHARP).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(coil, -.35F, SMOOTH).to(e, .25F, SHARP).to(1, 0, SMOOTH).build())
				.plane(1.20F)
				.pitch(SwingCurve.from(0).to(coil, .55F, SMOOTH).to(c, .60F, OUT).to(e, -1.40F, SHARP)
						.to(flick, -1.20F, OUT).to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(coil, .10F, SMOOTH).to(e, -.20F, SHARP).to(flick, .15F, OUT)
						.to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(coil, .26F, SMOOTH).to(e, -.36F, SHARP).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(coil, .10F, SMOOTH).to(e, -.04F, SHARP).to(flick, .04F, OUT)
						.to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(e, -.12F, SHARP).to(1, 0, SMOOTH).build())
				.build();
	}
}

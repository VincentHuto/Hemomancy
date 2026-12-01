package com.vincenthuto.hemomancy.client.player;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.IN;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.LINEAR;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SHARP;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;
import static com.vincenthuto.hemomancy.client.player.WeaponMotion.HELD_X;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingAxeArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;

/**
 * How the Living Axe's moves look. Tame and one-handed it chops: the old Ferric axe stroke (lift, hang, bite, wrench
 * free) is the forehand, a backhand cut comes back across, and an overhead hew finishes. Unleashed and two-handed, the
 * free hand on the stretched haft, it sweeps wide one way and back, then raises the axe high and hews it into the
 * ground.
 */
public final class LivingAxeMotions {
	private LivingAxeMotions() {
	}

	private static float contact(WeaponMove move) {
		return (float) move.windup() / move.total();
	}

	private static float strikeEnd(WeaponMove move) {
		return (float) (move.windup() + move.strike()) / move.total();
	}

	public static void register() {
		WeaponArtMotions.register(LivingAxeArtRules.FOREHAND_CHOP.id(), LivingWeaponPlayerPose.Stroke.AXE.motion());
		WeaponArtMotions.register(LivingAxeArtRules.BACKHAND_CHOP.id(), backhand(LivingAxeArtRules.BACKHAND_CHOP));
		WeaponArtMotions.register(LivingAxeArtRules.OVERHEAD_HEW.id(), hew(LivingAxeArtRules.OVERHEAD_HEW, 2.7F, false));
		WeaponArtMotions.register(LivingAxeArtRules.WIDE_SWEEP.id(), sweep(LivingAxeArtRules.WIDE_SWEEP, 1));
		WeaponArtMotions.register(LivingAxeArtRules.REVERSE_SWEEP.id(), sweep(LivingAxeArtRules.REVERSE_SWEEP, -1));
		WeaponArtMotions.register(LivingAxeArtRules.GROUND_HEW.id(), hew(LivingAxeArtRules.GROUND_HEW, 3.0F, true));
	}

	/** Tame backhand: the head is carried back across the body, then cuts out the other way. */
	private static WeaponMotion backhand(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), coil = c * .8F;
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(coil, -1.65F, SMOOTH).to(e, -.55F, SHARP).to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(coil, .75F, SMOOTH).to(e, -.55F, SHARP).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(coil, -.35F, SMOOTH).to(e, .32F, SHARP).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(coil, .25F, SMOOTH).to(e, -.40F, SHARP).to(1, 0, SMOOTH).build())
				.plane(-1.0F)
				.pitch(SwingCurve.from(0).to(coil, .65F, SMOOTH).to(e, -1.45F, SHARP).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(coil, -.28F, SMOOTH).to(e, .24F, SHARP).to(1, 0, SMOOTH).build())
				.jolt(e).build();
	}

	/** A hew from high overhead; two-handed, the free hand rides the haft up and down with the weapon hand. */
	private static WeaponMotion hew(WeaponMove move, float lift, boolean twoHanded) {
		float c = contact(move), e = strikeEnd(move), top = c * .75F;
		WeaponMotion.Builder builder = WeaponMotion.builder()
				.armX(SwingCurve.from(twoHanded ? -.85F : HELD_X).to(top, -lift, SMOOTH).to(c, -lift - .06F, LINEAR)
						.to(e, -.25F, IN).to(Math.min(1, e + .1F), -.45F, OUT).to(1, twoHanded ? -.85F : HELD_X, SMOOTH)
						.build())
				.armY(SwingCurve.from(twoHanded ? -.12F : 0).to(top, .10F, SMOOTH).to(1, twoHanded ? -.12F : 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(top, .14F, SMOOTH).to(e, -.16F, IN).to(1, 0, SMOOTH).build())
				.plane(.08F)
				.pitch(SwingCurve.from(0).to(top, .95F, SMOOTH).to(c, 1.0F, LINEAR).to(e, twoHanded ? -2.05F : -1.6F, IN)
						.to(Math.min(1, e + .1F), twoHanded ? -1.85F : -1.45F, OUT).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(top, .30F, SMOOTH).to(e, -.34F, IN).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(e, -.16F, IN).to(1, 0, SMOOTH).build())
				.jolt(e);
		if (twoHanded) {
			builder.offX(SwingCurve.from(-1.0F).to(top, -lift + .15F, SMOOTH).to(e, -.35F, IN).to(1, -1.0F, SMOOTH).build())
					.offY(SwingCurve.from(.55F).to(top, .40F, SMOOTH).to(e, .50F, IN).to(1, .55F, SMOOTH).build());
		} else {
			builder.offX(SwingCurve.from(0).to(top, -.45F, SMOOTH).to(e, .30F, IN).to(1, 0, SMOOTH).build());
		}
		return builder.build();
	}

	/** Unleashed sweep: both hands on the haft, a flat cut across the front at full speed; {@code side} picks the way. */
	private static WeaponMotion sweep(WeaponMove move, float side) {
		float c = contact(move), e = strikeEnd(move), coil = c * .8F;
		return WeaponMotion.builder()
				.armX(SwingCurve.from(-.85F).to(coil, -1.25F, SMOOTH).to(e, -1.30F, SHARP).to(1, -.85F, SMOOTH).build())
				.armY(SwingCurve.from(-.12F).to(coil, -.95F * side, SMOOTH).to(e, 1.0F * side, SHARP).to(1, -.12F, SMOOTH).build())
				.offX(SwingCurve.from(-1.0F).to(coil, -1.20F, SMOOTH).to(e, -1.25F, SHARP).to(1, -1.0F, SMOOTH).build())
				.offY(SwingCurve.from(.55F).to(coil, -.30F * side + .55F, SMOOTH).to(e, 1.15F * side, SHARP)
						.to(1, .55F, SMOOTH).build())
				.twist(SwingCurve.from(0).to(coil, .60F * side, SMOOTH).to(e, -.70F * side, SHARP).to(1, 0, SMOOTH).build())
				.plane(1.45F * side)
				.pitch(SwingCurve.from(0).to(coil, .55F, SMOOTH).to(e, -1.90F, SHARP).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(coil, .30F * side, SMOOTH).to(e, -.40F * side, SHARP).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(coil, .06F, SMOOTH).to(e, -.08F, SHARP).to(1, 0, SMOOTH).build())
				.build();
	}
}

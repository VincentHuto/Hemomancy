package com.vincenthuto.hemomancy.client.player;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.IN;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;
import static com.vincenthuto.hemomancy.client.player.WeaponMotion.HELD_X;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingBladeArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;

/**
 * How the Living Blade's moves look, ported from its old Animus strokes. The forehand is cocked high outside, then cut
 * diagonally down across the body; the backhand is drawn low across the body, then rises out to the outside. Each cut
 * is timed to its move: the cock fills the wind-up, the blade passes through on the strike ticks and follows through a
 * little after. Unleashed, the longer blade swings the same cuts a little wider and bites at the end.
 */
public final class LivingBladeMotions {
	/** How much wider the unleashed blade's cuts swing than the tame one's. */
	private static final float UNLEASHED_HEFT = 1.12F;

	private LivingBladeMotions() {
	}

	private static float contact(WeaponMove move) {
		return (float) move.windup() / move.total();
	}

	private static float strikeEnd(WeaponMove move) {
		return (float) (move.windup() + move.strike()) / move.total();
	}

	public static void register() {
		WeaponArtMotions.register(LivingBladeArtRules.FOREHAND.id(), forehand(LivingBladeArtRules.FOREHAND, 1, false));
		WeaponArtMotions.register(LivingBladeArtRules.BACKHAND.id(), backhand(LivingBladeArtRules.BACKHAND, 1, false));
		WeaponArtMotions.register(LivingBladeArtRules.UNLEASHED_FOREHAND.id(),
				forehand(LivingBladeArtRules.UNLEASHED_FOREHAND, UNLEASHED_HEFT, true));
		WeaponArtMotions.register(LivingBladeArtRules.UNLEASHED_BACKHAND.id(),
				backhand(LivingBladeArtRules.UNLEASHED_BACKHAND, UNLEASHED_HEFT, true));
	}

	/** First cut: cocked high outside, then a diagonal cut down across the body. */
	private static WeaponMotion forehand(WeaponMove move, float heft, boolean bites) {
		float c = contact(move), e = strikeEnd(move), coil = c * .7F, follow = e + (1 - e) * .2F;
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(coil, -2.30F, SMOOTH).to(e, -.35F, IN).to(follow, -.15F, OUT)
						.to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(coil, -.45F, SMOOTH).to(e, .55F * heft, IN).to(follow, .60F * heft, OUT)
						.to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(coil, .25F, SMOOTH).to(e, -.10F, IN).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(coil, .25F * heft, SMOOTH).to(e, -.30F * heft, IN).to(follow, -.34F * heft, OUT)
						.to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(coil, -.35F, SMOOTH).to(e, .25F, IN).to(1, 0, SMOOTH).build())
				.plane(.80F)
				.pitch(SwingCurve.from(0).to(coil, .55F * heft, SMOOTH).to(e, -1.55F * heft, IN).to(follow, -1.70F * heft, OUT)
						.to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(coil, .15F, SMOOTH).to(e, -.35F, IN).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(coil, .10F, SMOOTH).to(e, -.42F * heft, IN).to(follow, -.46F * heft, OUT)
						.to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(coil, .14F, SMOOTH).to(e, -.12F, IN).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(e, -.22F * heft, IN).to(1, 0, SMOOTH).build())
				.jolt(bites ? e : -1).build();
	}

	/** Answering cut: drawn low across the body, then a rising backhand to the outside. */
	private static WeaponMotion backhand(WeaponMove move, float heft, boolean bites) {
		float c = contact(move), e = strikeEnd(move), coil = c * .7F, follow = e + (1 - e) * .2F;
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(coil, -.25F, SMOOTH).to(e, -1.95F, IN).to(follow, -2.10F, OUT)
						.to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(coil, .60F, SMOOTH).to(e, -.50F * heft, IN).to(follow, -.56F * heft, OUT)
						.to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(coil, -.15F, SMOOTH).to(e, .30F, IN).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(coil, -.30F * heft, SMOOTH).to(e, .25F * heft, IN).to(follow, .28F * heft, OUT)
						.to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(coil, .20F, SMOOTH).to(e, -.30F, IN).to(1, 0, SMOOTH).build())
				.plane(1.10F)
				.pitch(SwingCurve.from(0).to(coil, -1.25F * heft, SMOOTH).to(e, .55F * heft, IN).to(follow, .70F * heft, OUT)
						.to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(coil, -.30F, SMOOTH).to(e, .25F, IN).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(coil, -.36F * heft, SMOOTH).to(e, .12F, IN).to(follow, .16F, OUT)
						.to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(coil, -.16F, SMOOTH).to(e, .12F, IN).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(e, -.20F * heft, IN).to(1, 0, SMOOTH).build())
				.jolt(bites ? e : -1).build();
	}
}

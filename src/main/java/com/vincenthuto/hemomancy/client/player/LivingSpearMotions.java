package com.vincenthuto.hemomancy.client.player;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.IN;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SHARP;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;

/**
 * How the Living Spear's moves look. It rests in the sword-spear's two-handed carry across the body (the same arms,
 * {@link PeoplesSteepleMotions#CARRY_X}); each thrust keeps the old Lux stroke's feel: drawn back along the shaft, driven
 * straight out down the look with a corkscrew, then reeled in, the free hand pushing the haft through. The chain ends in
 * a short flat sweep of the haft across the front.
 */
public final class LivingSpearMotions {
	private static final float CARRY_X = PeoplesSteepleMotions.CARRY_X;
	private static final float CARRY_Y = PeoplesSteepleMotions.CARRY_Y;
	private static final float CARRY_OFF_X = PeoplesSteepleMotions.CARRY_OFF_X;
	/** The free arm's yaw in the carry, as the motions author it (the carry's raw -.10 for the right hand). */
	private static final float CARRY_OFF_Y = -.10F;
	/** First person, the point held down the look between the draw and the drive (the sword-spear's thrust frame). */
	private static final float LEVEL_PITCH = -1.35F;

	private LivingSpearMotions() {
	}

	private static float contact(WeaponMove move) {
		return (float) move.windup() / move.total();
	}

	private static float strikeEnd(WeaponMove move) {
		return (float) (move.windup() + move.strike()) / move.total();
	}

	public static void register() {
		WeaponArtMotions.register(LivingSpearArtRules.THRUST_ONE.id(), thrust(LivingSpearArtRules.THRUST_ONE, 0, 1));
		WeaponArtMotions.register(LivingSpearArtRules.THRUST_TWO.id(), thrust(LivingSpearArtRules.THRUST_TWO, .10F, -1));
		WeaponArtMotions.register(LivingSpearArtRules.THRUST_THREE.id(), thrust(LivingSpearArtRules.THRUST_THREE, -.08F, 1));
		WeaponArtMotions.register(LivingSpearArtRules.HAFT_SWEEP.id(), sweep(LivingSpearArtRules.HAFT_SWEEP));
	}

	/**
	 * A thrust: out of the carry the shaft is drawn back with the weapon shoulder (the old stroke's .22), then driven down
	 * the look as the shoulder turns through, the head corkscrewing ({@code turn} picks the way), held a beat at full
	 * reach and reeled back in to the carry. {@code lean} tips the drive up or down a little so the chain does not repeat.
	 */
	private static WeaponMotion thrust(WeaponMove move, float lean, float turn) {
		float c = contact(move), e = strikeEnd(move), draw = c * .6F, held = Math.min(1, e + .12F);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(CARRY_X).to(draw, CARRY_X + .10F, SMOOTH).to(e, -1.55F + lean, IN)
						.to(held, -1.50F + lean, OUT).to(1, CARRY_X, SMOOTH).build())
				.armY(SwingCurve.from(CARRY_Y).to(draw, CARRY_Y + .12F, SMOOTH).to(e, .12F, IN).to(held, .10F, OUT)
						.to(1, CARRY_Y, SMOOTH).build())
				.offX(SwingCurve.from(CARRY_OFF_X).to(draw, CARRY_OFF_X + .05F, SMOOTH).to(e, -1.20F + lean, IN)
						.to(1, CARRY_OFF_X, SMOOTH).build())
				.offY(SwingCurve.from(CARRY_OFF_Y).to(draw, .10F, SMOOTH).to(e, .60F, IN).to(1, CARRY_OFF_Y, SMOOTH).build())
				.twist(SwingCurve.from(0).to(draw, .30F, SMOOTH).to(e, -.25F, IN).to(held, -.22F, OUT).to(1, 0, SMOOTH)
						.build())
				// First person: drawn back toward the eye, then the point drives out down the look and reels in.
				.pitch(SwingCurve.from(LEVEL_PITCH).to(draw, LEVEL_PITCH + .06F, SMOOTH).to(e, LEVEL_PITCH - .15F - lean, IN)
						.to(1, LEVEL_PITCH, SMOOTH).build())
				.roll(SwingCurve.from(0).to(draw, -.10F * turn, SMOOTH).to(e, .25F * turn, IN).to(held, .30F * turn, OUT)
						.to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(-.12F).to(draw, -.08F, SMOOTH).to(e, -.24F, IN).to(1, -.12F, SMOOTH).build())
				.y(SwingCurve.from(-.02F).to(draw, -.06F, SMOOTH).to(e, .04F + lean * .5F, IN).to(1, -.02F, SMOOTH).build())
				.z(SwingCurve.from(.06F).to(draw, .26F, SMOOTH).to(e, -.55F, IN).to(held, -.50F, OUT).to(1, .06F, SMOOTH)
						.build())
				.build();
	}

	/** The haft swept flat across the front, both hands on it, the free hand pushing the butt through. */
	private static WeaponMotion sweep(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), coil = c * .8F;
		return WeaponMotion.builder()
				.armX(SwingCurve.from(CARRY_X).to(coil, -1.05F, SMOOTH).to(e, -1.25F, SHARP).to(1, CARRY_X, SMOOTH).build())
				.armY(SwingCurve.from(CARRY_Y).to(coil, -.70F, SMOOTH).to(e, .95F, SHARP).to(1, CARRY_Y, SMOOTH).build())
				.offX(SwingCurve.from(CARRY_OFF_X).to(coil, -1.10F, SMOOTH).to(e, -1.20F, SHARP).to(1, CARRY_OFF_X, SMOOTH)
						.build())
				.offY(SwingCurve.from(CARRY_OFF_Y).to(coil, .20F, SMOOTH).to(e, 1.10F, SHARP).to(1, CARRY_OFF_Y, SMOOTH)
						.build())
				.twist(SwingCurve.from(0).to(coil, .55F, SMOOTH).to(e, -.65F, SHARP).to(1, 0, SMOOTH).build())
				.plane(1.45F)
				.pitch(SwingCurve.from(LEVEL_PITCH).to(coil, .55F, SMOOTH).to(e, -1.90F, SHARP).to(1, LEVEL_PITCH, SMOOTH)
						.build())
				.x(SwingCurve.from(-.12F).to(coil, .30F, SMOOTH).to(e, -.40F, SHARP).to(1, -.12F, SMOOTH).build())
				.y(SwingCurve.from(-.02F).to(coil, .04F, SMOOTH).to(e, -.06F, SHARP).to(1, -.02F, SMOOTH).build())
				.build();
	}
}

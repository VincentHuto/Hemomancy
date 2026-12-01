package com.vincenthuto.hemomancy.client.player;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.IN;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.LINEAR;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SHARP;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;
import static com.vincenthuto.hemomancy.client.player.WeaponMotion.HELD_X;

import com.vincenthuto.hemomancy.common.item.unstained.tool.PeoplesSteepleRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;

/**
 * How the People's Steeple's moves look. Progress runs over the whole move, so a move's contact sits at its wind-up's
 * share of its length (the down-cut's 8 of 21 ticks: .38). The greatsword's cuts coil far and pass the front at full
 * speed; the sword-spear's thrusts start from a low two-handed guard and drive the point straight down the look, the
 * free hand riding the haft behind the weapon hand.
 */
public final class PeoplesSteepleMotions {
	private PeoplesSteepleMotions() {
	}

	/** The sword-spear's carry across the body (raw arm angles; arm yaw here is the motions' "inward"), shared with the rest. */
	public static final float CARRY_X = -.30F, CARRY_Y = 1.15F, CARRY_OFF_X = -.75F;
	/** Radians each raised arm rolls inward so the hands meet on the grip above the head. */
	private static final float GRIP_ROLL = .32F;
	/** Third-person arm yaw that lays the sword-spear's point on the look from the hip, for thrusts and the charge. */
	private static final float THRUST_Y = .75F;

	private static float contact(WeaponMove move) {
		return (float) move.windup() / move.total();
	}

	private static float strikeEnd(WeaponMove move) {
		return (float) (move.windup() + move.strike()) / move.total();
	}

	public static void register() {
		WeaponArtMotions.register(PeoplesSteepleRules.DOWN_CUT.id(), downCut(PeoplesSteepleRules.DOWN_CUT));
		WeaponArtMotions.register(PeoplesSteepleRules.RISING_BACKHAND.id(), risingBackhand(PeoplesSteepleRules.RISING_BACKHAND));
		WeaponArtMotions.register(PeoplesSteepleRules.OVERHEAD_SLAM.id(), overhead(PeoplesSteepleRules.OVERHEAD_SLAM, 2.95F));
		WeaponArtMotions.register(PeoplesSteepleRules.CHARGED_CLEAVE.id(), overhead(PeoplesSteepleRules.CHARGED_CLEAVE, 3.1F));
		WeaponArtMotions.register(PeoplesSteepleRules.GREATSWORD_IGNITE.id(), raise(PeoplesSteepleRules.GREATSWORD_IGNITE));
		WeaponArtMotions.register(PeoplesSteepleRules.POKE_ONE.id(), poke(PeoplesSteepleRules.POKE_ONE, 0));
		WeaponArtMotions.register(PeoplesSteepleRules.POKE_TWO.id(), poke(PeoplesSteepleRules.POKE_TWO, .12F));
		WeaponArtMotions.register(PeoplesSteepleRules.POKE_THREE.id(), poke(PeoplesSteepleRules.POKE_THREE, -.10F));
		WeaponArtMotions.register(PeoplesSteepleRules.SPINNING_SWEEP.id(), spin(PeoplesSteepleRules.SPINNING_SWEEP));
		WeaponArtMotions.register(PeoplesSteepleRules.RUN_THROUGH.id(), runThrough(PeoplesSteepleRules.RUN_THROUGH));
		WeaponArtMotions.register(PeoplesSteepleRules.SPEAR_IGNITE.id(), plant(PeoplesSteepleRules.SPEAR_IGNITE));
	}

	/** Greatsword, first cut: the blade is cocked high outside, then falls diagonally across the body. */
	private static WeaponMotion downCut(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), coil = c * .8F;
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(coil, -2.65F, SMOOTH).to(c, -2.75F, OUT).to(e, -.35F, SHARP)
						.to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(coil, -.55F, SMOOTH).to(e, .65F, SHARP).to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(coil, .30F, SMOOTH).to(e, -.12F, SHARP).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(coil, .35F, SMOOTH).to(e, -.42F, SHARP).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(coil, -.55F, SMOOTH).to(e, .35F, SHARP).to(1, 0, SMOOTH).build())
				.plane(.85F)
				.pitch(SwingCurve.from(0).to(coil, .70F, SMOOTH).to(c, .78F, OUT).to(e, -1.85F, SHARP)
						.to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(coil, .18F, SMOOTH).to(e, -.40F, SHARP).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(coil, .14F, SMOOTH).to(e, -.48F, SHARP).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(coil, .18F, SMOOTH).to(e, -.16F, SHARP).to(1, 0, SMOOTH).build())
				.jolt(e).build();
	}

	/** Greatsword, second cut: carried round low across the body, it rises back out the way it came. */
	private static WeaponMotion risingBackhand(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), coil = c * .8F;
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(coil, -.15F, SMOOTH).to(c, -.10F, OUT).to(e, -2.10F, SHARP)
						.to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(coil, .70F, SMOOTH).to(e, -.60F, SHARP).to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(coil, -.10F, SMOOTH).to(e, .35F, SHARP).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(coil, -.40F, SMOOTH).to(e, .38F, SHARP).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(coil, .30F, SMOOTH).to(e, -.45F, SHARP).to(1, 0, SMOOTH).build())
				.plane(-.95F)
				.pitch(SwingCurve.from(0).to(coil, -1.30F, SMOOTH).to(e, .85F, SHARP).to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(coil, -.30F, SMOOTH).to(e, .30F, SHARP).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(coil, -.30F, SMOOTH).to(e, .22F, SHARP).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(coil, -.12F, SMOOTH).to(e, .14F, SHARP).to(1, 0, SMOOTH).build())
				.build();
	}

	/**
	 * Greatsword slam and charged cleave: both hands meet on the grip above the head, it hangs at the top, then falls
	 * straight down and bites. Raised that high, yaw cannot bring the arms together, so both roll inward onto the grip
	 * (the owner's note of 2026-11-30: the free hand hung beside the head).
	 */
	private static WeaponMotion overhead(WeaponMove move, float lift) {
		float c = contact(move), e = strikeEnd(move), top = c * .75F;
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(top, -lift, SMOOTH).to(c, -lift - .08F, LINEAR).to(e, -.30F, IN)
						.to(Math.min(1, e + .08F), -.42F, OUT).to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(top, .12F, SMOOTH).to(e, .18F, IN).to(1, 0, SMOOTH).build())
				.armZ(SwingCurve.from(0).to(top, GRIP_ROLL, SMOOTH).to(c, GRIP_ROLL, LINEAR).to(e, .10F, IN)
						.to(1, 0, SMOOTH).build())
				.offZ(SwingCurve.from(0).to(top, GRIP_ROLL + .04F, SMOOTH).to(c, GRIP_ROLL + .04F, LINEAR).to(e, .12F, IN)
						.to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(top, -lift + .1F, SMOOTH).to(c, -lift, LINEAR).to(e, -.40F, IN)
						.to(1, 0, SMOOTH).build())
				.offY(SwingCurve.from(0).to(top, .45F, SMOOTH).to(e, .50F, IN).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(top, .10F, SMOOTH).to(e, -.12F, IN).to(1, 0, SMOOTH).build())
				.plane(.10F)
				.pitch(SwingCurve.from(0).to(top, .95F, SMOOTH).to(c, 1.0F, LINEAR).to(e, -1.70F, IN)
						.to(Math.min(1, e + .08F), -1.55F, OUT).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(top, -.18F, SMOOTH).to(e, -.24F, IN).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(top, .34F, SMOOTH).to(c, .36F, LINEAR).to(e, -.32F, IN).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(e, -.18F, IN).to(1, 0, SMOOTH).build())
				.jolt(e).build();
	}

	/** Greatsword wreathing: raised upright before the face, the free hand drawn along the flat. */
	private static WeaponMotion raise(WeaponMove move) {
		float c = contact(move);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(HELD_X).to(c, -1.55F, SMOOTH).to(.6F, -1.5F, LINEAR).to(1, HELD_X, SMOOTH).build())
				.armY(SwingCurve.from(0).to(c, .35F, SMOOTH).to(1, 0, SMOOTH).build())
				.offX(SwingCurve.from(0).to(c, -1.70F, SMOOTH).to(.6F, -2.1F, OUT).to(1, 0, SMOOTH).build())
				.offY(SwingCurve.from(0).to(c, .65F, SMOOTH).to(1, 0, SMOOTH).build())
				.pitch(SwingCurve.from(0).to(c, .25F, SMOOTH).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(c, -.34F, SMOOTH).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(c, .16F, SMOOTH).to(1, 0, SMOOTH).build())
				.build();
	}

	/** Sword-spear thrust: from a low two-handed guard the point drives straight out down the look and draws back. */
	private static WeaponMotion poke(WeaponMove move, float lean) {
		float c = contact(move), e = strikeEnd(move);
		return WeaponMotion.builder()
				// Third person (the owner's note of 2026-11-30: it bashed side to side with the flat): the point is brought
				// round to the front early in the wind-up and stays on the look; the weapon hand draws back to the hip, the
				// shoulder with it, then drives the haft straight out past the free hand, and the spear settles back across.
				// The weapon arm keeps the carry's pitch, the only pitch that holds the spear level (a lower arm drops the
				// point, a raised one stands it up), so the drive comes from the shoulders turning through.
				.armX(SwingCurve.from(CARRY_X).to(c, CARRY_X + .03F, SMOOTH).to(e, CARRY_X - .06F + lean * .3F, SHARP)
						.to(1, CARRY_X, SMOOTH).build())
				.armY(SwingCurve.from(CARRY_Y).to(c * .6F, THRUST_Y, SMOOTH).to(c, THRUST_Y + .02F, SMOOTH)
						.to(e, THRUST_Y - .08F, SHARP).to(1, CARRY_Y, SMOOTH).build())
				.offX(SwingCurve.from(CARRY_OFF_X).to(c, -.55F, SMOOTH).to(e, -1.20F + lean, SHARP)
						.to(1, CARRY_OFF_X, SMOOTH).build())
				.offY(SwingCurve.from(0).to(c, .35F, SMOOTH).to(e, .55F, SHARP).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(c, .55F, SMOOTH).to(e, -.55F, SHARP).to(1, 0, SMOOTH).build())
				.pitch(SwingCurve.from(-1.35F).to(c, -1.30F, SMOOTH).to(e, -1.50F - lean, SHARP).to(1, -1.35F, SMOOTH).build())
				.x(SwingCurve.from(-.12F).to(e, -.20F, SHARP).to(1, -.12F, SMOOTH).build())
				.y(SwingCurve.from(-.02F).to(c, .02F, SMOOTH).to(e, .04F + lean * .5F, SHARP).to(1, -.02F, SMOOTH).build())
				.z(SwingCurve.from(.06F).to(c, .14F, SMOOTH).to(e, -.42F, SHARP).to(1, .06F, SMOOTH).build())
				.build();
	}

	/** Sword-spear spin: the haft swings round the body once, flat, the free hand pushing the butt through. */
	private static WeaponMotion spin(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move);
		return WeaponMotion.builder()
				// Third person: the spear held level at the waist, the point wound out to the weapon side with the shoulder
				// drawn back, then carried flat round the front to the far side by the turning body, ending where the carry
				// lies (tip to the left), rather than a raised arm swiping the haft upright.
				.armX(SwingCurve.from(CARRY_X).to(c, CARRY_X - .02F, SMOOTH).to(e, CARRY_X - .04F, LINEAR).to(1, CARRY_X, SMOOTH).build())
				.armY(SwingCurve.from(CARRY_Y).to(c, -.30F, SMOOTH).to(e, 2.40F, LINEAR).to(1, CARRY_Y, SMOOTH).build())
				.offX(SwingCurve.from(CARRY_OFF_X).to(c, -.55F, SMOOTH).to(e, -.90F, LINEAR).to(1, CARRY_OFF_X, SMOOTH).build())
				.offY(SwingCurve.from(0).to(c, -.20F, SMOOTH).to(e, .60F, LINEAR).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(c, .90F, SMOOTH).to(e, -1.00F, LINEAR).to(1, 0, SMOOTH).build())
				.plane(1.45F)
				.pitch(SwingCurve.from(-1.35F).to(c, .85F, SMOOTH).to(e, -2.20F, LINEAR).to(1, -1.35F, SMOOTH).build())
				.x(SwingCurve.from(-.12F).to(c, .30F, SMOOTH).to(e, -.50F, LINEAR).to(1, -.12F, SMOOTH).build())
				.y(SwingCurve.from(-.02F).to(c, -.06F, SMOOTH).to(1, -.02F, SMOOTH).build())
				.build();
	}

	/** Sword-spear charge: braced low, the point held level ahead through the whole run, then the last drive. */
	private static WeaponMotion runThrough(WeaponMove move) {
		float c = contact(move), e = strikeEnd(move), drive = c + (e - c) * .8F;
		return WeaponMotion.builder()
				// Third person: braced low with the point level on the look for the whole run (a raised arm would stand
				// the spear upright), then the last drive straight out.
				.armX(SwingCurve.from(CARRY_X).to(c, CARRY_X + .02F, SMOOTH).to(drive, CARRY_X, LINEAR).to(e, CARRY_X - .06F, SHARP)
						.to(1, CARRY_X, SMOOTH).build())
				.armY(SwingCurve.from(CARRY_Y).to(c, THRUST_Y, SMOOTH).to(drive, THRUST_Y, LINEAR).to(e, THRUST_Y - .08F, SHARP)
						.to(1, CARRY_Y, SMOOTH).build())
				.offX(SwingCurve.from(CARRY_OFF_X).to(c, -.60F, SMOOTH).to(drive, -.65F, LINEAR).to(e, -1.25F, SHARP)
						.to(1, CARRY_OFF_X, SMOOTH).build())
				.offY(SwingCurve.from(0).to(c, .40F, SMOOTH).to(e, .55F, SHARP).to(1, 0, SMOOTH).build())
				.twist(SwingCurve.from(0).to(c, .30F, SMOOTH).to(drive, .30F, LINEAR).to(e, -.25F, SHARP)
						.to(1, 0, SMOOTH).build())
				.pitch(SwingCurve.from(-1.35F).to(c, -1.45F, SMOOTH).to(1, -1.35F, SMOOTH).build())
				.x(SwingCurve.from(-.12F).to(c, -.22F, SMOOTH).to(1, -.12F, SMOOTH).build())
				.y(SwingCurve.from(-.02F).to(c, -.10F, SMOOTH).to(1, -.02F, SMOOTH).build())
				.z(SwingCurve.from(.06F).to(c, .20F, SMOOTH).to(drive, .10F, LINEAR).to(e, -.48F, SHARP)
						.to(1, .06F, SMOOTH).build())
				.build();
	}

	/** Sword-spear wreathing: the butt planted, the haft turned upright, both hands high on it. */
	private static WeaponMotion plant(WeaponMove move) {
		float c = contact(move);
		return WeaponMotion.builder()
				.armX(SwingCurve.from(-1.05F).to(c, -.95F, SMOOTH).to(1, -1.05F, SMOOTH).build())
				.armY(SwingCurve.from(-.10F).to(c, .25F, SMOOTH).to(1, -.10F, SMOOTH).build())
				.offX(SwingCurve.from(-1.05F).to(c, -1.25F, SMOOTH).to(1, -1.05F, SMOOTH).build())
				.offY(SwingCurve.from(.55F).to(c, .70F, SMOOTH).to(1, .55F, SMOOTH).build())
				.pitch(SwingCurve.from(-1.35F).to(c, .10F, SMOOTH).to(1, -1.35F, SMOOTH).build())
				.x(SwingCurve.from(-.12F).to(c, -.30F, SMOOTH).to(1, -.12F, SMOOTH).build())
				.y(SwingCurve.from(-.02F).to(c, -.18F, SMOOTH).to(1, -.02F, SMOOTH).build())
				.build();
	}
}

package com.vincenthuto.hemomancy.client.player;

import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.IN;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.OUT;
import static com.vincenthuto.hemomancy.client.player.SwingCurve.Ease.SMOOTH;
import static com.vincenthuto.hemomancy.client.player.WeaponMotion.HELD_X;

import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingClawsArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;

/**
 * How the Living Claws' rakes look. The old rake stroke (cocked high, torn down and across, then settled), timed to each
 * move: struck by the weapon hand, the weapon arm rakes while the claw on the free arm draws back to answer; struck by
 * the free hand ({@link WeaponArtMotions#registerOffHand}), the same rake mirrored onto the free arm while the weapon
 * arm draws back. First person the hand that strikes plays the rake, mirrored for the off hand, and the other rests.
 */
public final class LivingClawsMotions {
	private LivingClawsMotions() {
	}

	public static void register() {
		WeaponArtMotions.register(LivingClawsArtRules.MAIN_RAKE_INWARD.id(), rake(LivingClawsArtRules.MAIN_RAKE_INWARD, 1, false));
		WeaponArtMotions.register(LivingClawsArtRules.OFF_RAKE_INWARD.id(), rake(LivingClawsArtRules.OFF_RAKE_INWARD, 1, true));
		WeaponArtMotions.register(LivingClawsArtRules.MAIN_RAKE_OUTWARD.id(), rake(LivingClawsArtRules.MAIN_RAKE_OUTWARD, -1, false));
		WeaponArtMotions.register(LivingClawsArtRules.OFF_RAKE_OUTWARD.id(), rake(LivingClawsArtRules.OFF_RAKE_OUTWARD, -1, true));
		for (WeaponMove move : LivingClawsArtRules.OFF_HAND_RAKES) WeaponArtMotions.registerOffHand(move.id());
	}

	/**
	 * One rake; {@code direction} 1 tears down and inward, -1 down and outward. The claw is cocked high through the
	 * wind-up, tears through the strike (biting at its middle), follows through to the strike's end and settles. The
	 * striking arm's curves go on the weapon arm, or on the free arm for {@code offHand} (yaw, roll and twist then read
	 * mirrored, so the free arm rakes as the weapon arm's reflection).
	 */
	private static WeaponMotion rake(WeaponMove move, float direction, boolean offHand) {
		float contact = (float) move.windup() / move.total();
		float end = (float) (move.windup() + move.strike()) / move.total();
		float cock = contact * .7F, bite = (contact + end) / 2;
		SwingCurve strikeX = SwingCurve.from(HELD_X).to(cock, -2.20F, SMOOTH).to(bite, -.55F, IN).to(end, -.40F, OUT)
				.to(1, HELD_X, SMOOTH).build();
		SwingCurve strikeY = SwingCurve.from(0).to(cock, -.30F * direction, SMOOTH).to(bite, .40F * direction, IN)
				.to(1, 0, SMOOTH).build();
		SwingCurve strikeZ = SwingCurve.from(0).to(cock, .15F, SMOOTH).to(bite, -.05F, IN).to(1, 0, SMOOTH).build();
		// The other claw draws back as the striking one tears, ready to answer.
		SwingCurve answerX = SwingCurve.from(HELD_X).to(cock, HELD_X - .30F, SMOOTH).to(bite, HELD_X + .30F, IN)
				.to(1, HELD_X, SMOOTH).build();
		float turn = offHand ? -1 : 1;
		SwingCurve twist = SwingCurve.from(0).to(cock, .20F * direction * turn, SMOOTH)
				.to(bite, -.25F * direction * turn, IN).to(1, 0, SMOOTH).build();
		WeaponMotion.Builder builder = WeaponMotion.builder().twist(twist)
				.plane(.60F * direction)
				.pitch(SwingCurve.from(0).to(cock, .70F, SMOOTH).to(bite, -1.20F, IN).to(end, -1.30F, OUT)
						.to(1, 0, SMOOTH).build())
				.roll(SwingCurve.from(0).to(bite, -.30F * direction, IN).to(1, 0, SMOOTH).build())
				.x(SwingCurve.from(0).to(cock, direction > 0 ? .10F : -.25F, SMOOTH)
						.to(bite, direction > 0 ? -.30F : .12F, IN).to(1, 0, SMOOTH).build())
				.y(SwingCurve.from(0).to(cock, .18F, SMOOTH).to(bite, -.16F, IN).to(1, 0, SMOOTH).build())
				.z(SwingCurve.from(0).to(bite, -.26F, IN).to(1, 0, SMOOTH).build());
		if (offHand) {
			builder.offX(strikeX).offY(strikeY).offZ(strikeZ).armX(answerX);
		} else {
			builder.armX(strikeX).armY(strikeY).armZ(strikeZ).offX(answerX);
		}
		return builder.build();
	}
}

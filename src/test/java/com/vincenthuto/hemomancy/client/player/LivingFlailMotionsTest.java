package com.vincenthuto.hemomancy.client.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingFlailArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The Living Flail's weapon-art motions keep the old flail stroke's feel: lift, then a hard accelerating lash down. */
class LivingFlailMotionsTest {
	private static final Vector3f TIP = new Vector3f(0, .6F, 0);
	private static final SwingCurve FULL = SwingCurve.from(1).build();

	@Test
	void theSmashLiftsThenLandsAtSpeedOnItsFirstStrikeTick() {
		WeaponMove move = LivingFlailArtRules.OVERHAND_SMASH;
		WeaponMotion smash = LivingFlailMotions.smash(move);
		float contact = LivingFlailMotions.contact(move);
		float rest = tipY(smash, 0);
		float apex = tipY(smash, contact - .10F);
		assertTrue(apex > rest + .1F, "the smash must lift before the blow");
		assertTrue(apex > tipY(smash, contact) + .3F, "the smash must come down hard");
		float early = tipY(smash, contact - .09F) - tipY(smash, contact - .08F);
		float late = tipY(smash, contact - .02F) - tipY(smash, contact - .01F);
		assertTrue(late > early * 2, "the smash must accelerate into the blow");
		var overhead = smash.thirdPerson(contact - .10F, true, FULL);
		var landed = smash.thirdPerson(contact, true, FULL);
		assertTrue(overhead.armXRot() < -2.4F && landed.armXRot() > -.5F, "third person lifts overhead and drops");
		assertTrue(overhead.bodyYRot() > 0 && landed.bodyYRot() < 0, "the torso winds back, then turns through the blow");
	}

	@Test
	void theSweepCarriesTheHeadAcrossTheFront() {
		WeaponMove move = LivingFlailArtRules.WHIRLING_SWEEP;
		WeaponMotion sweep = LivingFlailMotions.sweep(move);
		float contact = LivingFlailMotions.contact(move);
		var coiled = sweep.thirdPerson(contact * .85F, true, FULL);
		var through = sweep.thirdPerson((float) (move.windup() + move.strike()) / move.total(), true, FULL);
		assertTrue(coiled.armXRot() < -1.2F && through.armXRot() < -1.2F, "the sweep is carried at arm's length");
		assertTrue(coiled.bodyYRot() > 0 && through.bodyYRot() < 0, "the torso turns through the sweep");
	}

	@Test
	void bothMovesLeaveAndReturnToTheRestingGripWithoutJumping() {
		for (WeaponMove move : new WeaponMove[]{LivingFlailArtRules.OVERHAND_SMASH, LivingFlailArtRules.WHIRLING_SWEEP}) {
			WeaponMotion motion = move == LivingFlailArtRules.OVERHAND_SMASH ? LivingFlailMotions.smash(move)
					: LivingFlailMotions.sweep(move);
			assertTrue(hand(motion, 0).equals(hand(motion, 1), .00001F), move.id() + " must end at rest");
			assertEquals(motion.thirdPerson(0, true, FULL).armXRot(), motion.thirdPerson(1, true, FULL).armXRot(), .00001F);
			Matrix4f previous = hand(motion, 0);
			for (int i = 1; i <= 4000; i++) {
				Matrix4f current = hand(motion, i / 4000.0F);
				assertTrue(point(previous, TIP).distance(point(current, TIP)) < .05F, move.id() + " jumps at " + i / 4000.0F);
				previous = current;
			}
		}
	}

	private static Matrix4f hand(WeaponMotion motion, float progress) {
		PoseStack poses = new PoseStack();
		motion.firstPerson(poses, progress, 0, true, FULL);
		return new Matrix4f(poses.last().pose());
	}

	private static Vector3f point(Matrix4f matrix, Vector3f local) {
		return new Vector3f(local).mulPosition(matrix);
	}

	private static float tipY(WeaponMotion motion, float progress) {
		return point(hand(motion, progress), TIP).y;
	}
}

package com.vincenthuto.hemomancy.client.player;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;

/** The sickle's weapon-art motions keep the old Mortem stroke's feel: the reap hooks inward and pulls the cut back. */
class LivingSickleMotionsTest {
	private static final Vector3f TIP = new Vector3f(0, .6F, 0);
	private static final Vector3f GRIP = new Vector3f();
	private static final SwingCurve WEIGHT = SwingCurve.from(0).to(.08F, 1, SwingCurve.Ease.OUT)
			.to(.88F, 1, SwingCurve.Ease.LINEAR).to(1, 0, SwingCurve.Ease.SMOOTH).build();

	private static Map<WeaponMove, WeaponMotion> all() {
		return Map.of(LivingSickleArtRules.REAP_CUT, LivingSickleMotions.reap(LivingSickleArtRules.REAP_CUT),
				LivingSickleArtRules.RETURN_REAP, LivingSickleMotions.returnReap(LivingSickleArtRules.RETURN_REAP),
				LivingSickleArtRules.HARVEST, LivingSickleMotions.harvest(LivingSickleArtRules.HARVEST),
				LivingSickleArtRules.HOOK_DRAW, LivingSickleMotions.hookDraw(LivingSickleArtRules.HOOK_DRAW),
				LivingSickleArtRules.HOOK_REND, LivingSickleMotions.hookRend(LivingSickleArtRules.HOOK_REND));
	}

	@Test
	void everyMoveLeavesAndReturnsToRestWithoutJumping() {
		all().forEach((move, motion) -> {
			float contact = (float) move.windup() / move.total();
			Matrix4f rest = hand(motion, 0);
			assertTrue(rest.equals(hand(motion, 1), .00001F), move.id() + " must end at rest");
			assertTrue(!rest.equals(hand(motion, contact), .05F), move.id() + " must actually move");
			Matrix4f previous = rest;
			for (int i = 1; i <= 4000; i++) {
				Matrix4f current = hand(motion, i / 4000.0F);
				assertTrue(point(previous, TIP).distance(point(current, TIP)) < .05F, move.id() + " jumps at " + i / 4000.0F);
				previous = current;
			}
		});
	}

	@Test
	void theReapHooksInwardAndPullsTheCutBack() {
		WeaponMotion reap = LivingSickleMotions.reap(LivingSickleArtRules.REAP_CUT);
		float cocked = .24F, hooked = .40F, drawn = .58F;
		assertTrue(tipDir(reap, hooked).x < tipDir(reap, cocked).x - .5F, "The reap lays the blade over across the body");
		assertTrue(gripZ(reap, hooked) < gripZ(reap, 0) - .1F, "The point reaches out to bite");
		assertTrue(gripZ(reap, drawn) > gripZ(reap, hooked) + .15F, "The hook draws back toward the reaper");
		var high = reap.thirdPerson(cocked, true, WEIGHT);
		var bite = reap.thirdPerson(hooked, true, WEIGHT);
		var low = reap.thirdPerson(drawn, true, WEIGHT);
		assertTrue(high.armXRot() < -2.2F && high.armYRot() > .5F, "Third person cocks the sickle high outside");
		assertTrue(bite.armYRot() < -.5F, "Then hooks inward across the body");
		assertTrue(low.armXRot() > -.6F && low.armYRot() < bite.armYRot(), "And draws through to finish low before the far hip");
	}

	@Test
	void theHookReachesFurtherAndDrawsHarderThanTheReap() {
		WeaponMotion reap = LivingSickleMotions.reap(LivingSickleArtRules.REAP_CUT);
		WeaponMotion hook = LivingSickleMotions.hookDraw(LivingSickleArtRules.HOOK_DRAW);
		float reapBite = (float) LivingSickleArtRules.REAP_CUT.windup() / LivingSickleArtRules.REAP_CUT.total();
		float hookBite = (float) LivingSickleArtRules.HOOK_DRAW.windup() / LivingSickleArtRules.HOOK_DRAW.total();
		assertTrue(gripZ(hook, hookBite) < gripZ(reap, reapBite) - .05F, "The hook does not reach past the reap");
		float hookPull = gripZ(hook, hookBite + .25F) - gripZ(hook, hookBite);
		float reapPull = gripZ(reap, reapBite + .18F) - gripZ(reap, reapBite);
		assertTrue(hookPull > reapPull, "The hook's draw pulls back no harder than the reap's");
	}

	private static Matrix4f hand(WeaponMotion motion, float progress) {
		PoseStack poses = new PoseStack();
		motion.firstPerson(poses, progress, 0, true, WEIGHT);
		return new Matrix4f(poses.last().pose());
	}

	private static Vector3f point(Matrix4f matrix, Vector3f local) {
		return new Vector3f(local).mulPosition(matrix);
	}

	private static float gripZ(WeaponMotion motion, float progress) {
		return point(hand(motion, progress), GRIP).z;
	}

	private static Vector3f tipDir(WeaponMotion motion, float progress) {
		return new Vector3f(0, 1, 0).mulDirection(hand(motion, progress));
	}
}

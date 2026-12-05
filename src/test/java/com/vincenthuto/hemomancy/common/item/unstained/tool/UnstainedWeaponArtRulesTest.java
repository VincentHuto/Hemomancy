package com.vincenthuto.hemomancy.common.item.unstained.tool;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Weapon arts stage 3 (2026-12-04): the dagger's one thrust lasts about as long as its vanilla attack cooldown and lands
 * where its old stroke made contact. Since the owner's ruling of 2026-12-05 the glaive and the warhammer take both hands:
 * the glaive chains as the Steeple's sword-spear does (pokes, its broad cut, a spin, a held run-through) and the warhammer
 * as the unleashed Living Axe (two wide swings, then a slam into the ground with a ring).
 */
class UnstainedWeaponArtRulesTest {
	private static final float CONTACT_SLACK = 0.04F;

	private static float contact(WeaponMove move) {
		return (float) move.windup() / move.total();
	}

	/** Vanilla's ticks between full-strength attacks for an item of {@code attackSpeedModifier}. */
	private static double cadence(double attackSpeedModifier) {
		return 20.0D / (4.0D + attackSpeedModifier);
	}

	@Test
	void theDaggerThrustsQuicklyAndLandsWhereTheOldStrokeDid() {
		WeaponMove thrust = AbsolutionDaggerArtRules.THRUST;
		assertEquals(.34F, contact(thrust), CONTACT_SLACK);
		assertEquals(cadence(-1.8D), thrust.total(), 1.0D);
		assertTrue(thrust.shape() instanceof HitShape.Line, "a thrust reaches down the look");
	}

	@Test
	void theDaggersExecutionBonusGrowsWithTheWound() {
		assertEquals(0.0F, AbsolutionDaggerArtRules.executionBonus(20.0F, 20.0F), 1.0E-6F, "nothing on a whole body");
		assertEquals(2.5F, AbsolutionDaggerArtRules.executionBonus(10.0F, 20.0F), 1.0E-6F, "half of the 5 at half health");
		assertEquals(0.0F, AbsolutionDaggerArtRules.executionBonus(5.0F, 0.0F), 1.0E-6F, "no health pool, no bonus");
	}

	@Test
	void theGlaiveChainsAsTheSwordSpearWithItsCutKept() {
		assertEquals(List.of(SilthmereGlaiveArtRules.POKE_ONE, SilthmereGlaiveArtRules.POKE_TWO, SilthmereGlaiveArtRules.CUT,
				SilthmereGlaiveArtRules.SPIN), SilthmereGlaiveArtRules.MOVESET.lights());
		HitShape.Line poke = (HitShape.Line) SilthmereGlaiveArtRules.POKE_ONE.shape();
		assertEquals(4.5D, poke.length(), 1.0E-9D, "a poke reaches vanilla's 3 blocks and the glaive's +1.5");
		HitShape.Arc arc = (HitShape.Arc) SilthmereGlaiveArtRules.CUT.shape();
		assertEquals(120.0D, arc.angleDegrees(), 1.0E-9D, "the old cleave's 120 degree cone");
		assertEquals(4.5D, arc.radius(), 1.0E-9D);
		assertTrue(SilthmereGlaiveArtRules.SPIN.shape() instanceof HitShape.Ring, "the chain ends in a spin all round");
		assertEquals(SilthmereGlaiveArtRules.RUN_THROUGH,
				SilthmereGlaiveArtRules.MOVESET.heavy().orElseThrow().move(), "held use is the run-through");
	}

	@Test
	void theWarhammerChainsAsTheUnleashedAxeAndLeavesItsKnockbackToTheItem() {
		assertEquals(List.of(UnstainedWarhammerArtRules.SWING, UnstainedWarhammerArtRules.REVERSE_SWING,
				UnstainedWarhammerArtRules.SLAM), UnstainedWarhammerArtRules.MOVESET.lights());
		HitShape.Both slam = (HitShape.Both) UnstainedWarhammerArtRules.SLAM.shape();
		assertTrue(slam.first() instanceof HitShape.Line && slam.second() instanceof HitShape.Ring,
				"the slam lands down the look and rings out round the wielder, as the axe's hew");
		assertEquals(.42F, contact(UnstainedWarhammerArtRules.SLAM), CONTACT_SLACK, "the old slam's contact");
		for (WeaponMove move : UnstainedWarhammerArtRules.MOVESET.lights()) {
			assertEquals(0.0F, move.knockback(), move.id() + ": the item's purity-scaled push is the hammer's knockback");
		}
	}
}

package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ductilis blood woken (ground blood, stage 3): the arc's jumps, the impulse's hops and the looks' cue counts. */
class DuctilisWakingRulesTest {
	@Test
	void theApprovedNumbers() {
		assertEquals(3.0F, DuctilisWakingRules.ARC_DAMAGE);
		assertEquals(1, DuctilisWakingRules.ARC_LEVELS);
		assertEquals(1, DuctilisWakingRules.ARC_JUMPS);
		assertEquals(SympathyRules.REACH, DuctilisWakingRules.JUMP_REACH, 1.0E-9D);
		assertEquals(3, DuctilisWakingRules.IMPULSE_HOPS);
		assertTrue(DuctilisWakingRules.LIVE_TICKS <= SympathyRules.TURNED_TICKS, "the live pool outlasts the longest turn");
		assertEquals(0, DuctilisWakingRules.SHOCK_GAP % SympathyRules.ROLL_TICKS, "the shock's gap is not a whole number of visits");
	}

	@Test
	void theArcJumpsOnceAndOnceMoreForEachConductor() {
		assertTrue(DuctilisWakingRules.jumpsOn(1, 0), "the arc did not jump from its first body");
		assertFalse(DuctilisWakingRules.jumpsOn(2, 0), "a plain arc jumped twice");
		assertTrue(DuctilisWakingRules.jumpsOn(2, 1), "a conductor did not pass the arc one jump further");
		assertFalse(DuctilisWakingRules.jumpsOn(3, 1));
		assertTrue(DuctilisWakingRules.jumpsOn(3, 2));
		assertFalse(DuctilisWakingRules.jumpsOn(DuctilisWakingRules.MOST_ARCED, 10), "the arc struck past its most");
	}

	@Test
	void theImpulseHopsUpToThreeAndNeverPastTheMajorsTargets() {
		assertEquals(1, DuctilisWakingRules.hops(4.0F));
		assertEquals(2, DuctilisWakingRules.hops(20.0F));
		assertEquals(3, DuctilisWakingRules.hops(80.0F));
		for (float ml = 0.0F; ml <= 400.0F; ml += 4.0F) {
			assertTrue(DuctilisWakingRules.hops(ml) <= SympathyRules.majorTargets(ml));
			assertTrue(DuctilisWakingRules.hops(ml) <= DuctilisWakingRules.IMPULSE_HOPS);
		}
		assertEquals(SympathyRules.majorDamage(30.0F), DuctilisWakingRules.impulseDamage(30.0F), 1.0E-6F);
		assertTrue(DuctilisWakingRules.fullStack(3, 3));
		assertFalse(DuctilisWakingRules.fullStack(2, 3));
		assertTrue(DuctilisWakingRules.fullStack(5, 5));
	}

	@Test
	void theCuesCarryWhatTheLooksRead() {
		for (int facing = 0; facing < 6; facing++) {
			int cue = DuctilisWakingRules.facingCue(facing);
			assertTrue(cue >= 1 && cue <= 6);
			assertFalse(DuctilisWakingRules.touchCue(cue));
			assertEquals(facing, DuctilisWakingRules.facingOf(cue));
		}
		assertTrue(DuctilisWakingRules.touchCue(DuctilisWakingRules.TOUCH_CUE));
		for (int leg = 0; leg < 4; leg++) {
			int cue = DuctilisWakingRules.legCue(leg, 731);
			assertEquals(leg, DuctilisWakingRules.legOf(cue));
			assertEquals(731, DuctilisWakingRules.legSeed(cue));
		}
		for (int hop = 0; hop < 4; hop++) {
			for (boolean arrived : new boolean[] {false, true}) {
				for (boolean seized : new boolean[] {false, true}) {
					int cue = DuctilisWakingRules.impulseCue(hop, arrived, seized);
					assertTrue(cue >= 1, "an impulse's cue read as empty");
					assertEquals(hop, DuctilisWakingRules.hopOf(cue));
					assertEquals(arrived, DuctilisWakingRules.arrived(cue));
					assertEquals(seized, DuctilisWakingRules.seized(cue));
				}
			}
		}
	}
}

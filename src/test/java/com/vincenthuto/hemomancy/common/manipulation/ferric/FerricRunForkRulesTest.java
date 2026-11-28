package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRunRules.Candidate;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Magnetism family's run (blood moveset, stage 3): the fork rule, the fork's travel and sinking, and the seek. */
class FerricRunForkRulesTest {
	private static Candidate needled(int id, double distance) {
		return new Candidate(id, distance, true, true, false);
	}

	@Test
	void forksAreOneANeedleToTheNearestNeedledBodies() {
		List<Candidate> near = List.of(needled(3, 4.0D), needled(2, 2.0D), needled(4, 5.0D),
				new Candidate(5, 1.0D, false, true, false));
		assertEquals(List.of(2, 3), FerricRunRules.forkTargets(1, 2, false, 0, near), "two needles did not send two forks, nearest first");
		assertEquals(List.of(2, 3, 4), FerricRunRules.forkTargets(1, 5, false, 0, near), "a fork went to a body with no needle");
	}

	@Test
	void aForkNeverGoesToTheBittenBodyATakenBodyOrOneOutOfReach() {
		List<Candidate> near = List.of(needled(1, 0.0D), new Candidate(2, 2.0D, true, true, true),
				new Candidate(3, 2.5D, true, false, false), needled(4, FerricRunRules.FORK_RADIUS + 0.1D), needled(5, 3.0D));
		assertEquals(List.of(5), FerricRunRules.forkTargets(1, 3, false, 0, near));
	}

	@Test
	void aRunSendsSixForksAtMostAndABodyForksOnce() {
		List<Candidate> near = List.of(needled(2, 1.0D), needled(3, 2.0D), needled(4, 3.0D));
		assertEquals(List.of(2), FerricRunRules.forkTargets(1, 3, false, FerricRunRules.MAX_FORKS - 1, near));
		assertEquals(List.of(), FerricRunRules.forkTargets(1, 3, false, FerricRunRules.MAX_FORKS, near));
		assertEquals(List.of(), FerricRunRules.forkTargets(1, 3, true, 0, near), "a body forked twice in one run");
	}

	@Test
	void oneNeedleIsSpentAForkAndTheRestStay() {
		assertEquals(1, FerricRunRules.needlesAfterForks(3, 2));
		assertEquals(3, FerricRunRules.needlesAfterForks(3, 0), "needles with nowhere to go were spent");
		assertEquals(0, FerricRunRules.needlesAfterForks(1, 4));
	}

	@Test
	void aForkSinksPastItsLeashAtTheEndOfItsLifeOrWithItsTargetGone() {
		assertFalse(FerricRunRules.forkSinks(5.0D, 3, true, true));
		assertTrue(FerricRunRules.forkSinks(FerricRunRules.FORK_LEASH + 0.5D, 3, true, true), "a fork chased a target that fled");
		assertTrue(FerricRunRules.forkSinks(1.0D, FerricRunRules.FORK_LIFE, true, true), "a fork outlived its life");
		assertTrue(FerricRunRules.forkSinks(1.0D, 3, false, true));
		assertTrue(FerricRunRules.forkSinks(1.0D, 3, true, false));
		assertTrue(FerricRunRules.forkBites(0.9D, 0.6D));
		assertFalse(FerricRunRules.forkBites(1.5D, 0.6D));
	}

	@Test
	void aForkTurnsAtMostItsTurnATickAndCrawlsAtItsPace() {
		double[] heading = FerricRunRules.turn(1.0D, 0.0D, 0.0D, 1.0D, FerricRunRules.FORK_TURN);
		assertEquals(Math.toRadians(FerricRunRules.FORK_TURN), Math.atan2(heading[1], heading[0]), 1.0E-9D);
		double[] straight = FerricRunRules.turn(1.0D, 0.0D, 3.0D, 0.1D, FerricRunRules.FORK_TURN);
		assertEquals(Math.atan2(0.1D, 3.0D), Math.atan2(straight[1], straight[0]), 1.0E-9D, "a small turn was not taken whole");
		double[] next = FerricRunRules.step(0.0D, 0.0D, new double[] {1.0D, 0.0D}, FerricRunRules.FORK_SPEED);
		assertEquals(FerricRunRules.FORK_SPEED, next[0], 1.0E-9D);
	}

	@Test
	void theHeadSeeksANeedledBodyNearItAndInFront() {
		assertTrue(FerricRunRules.seeks(3.0D, 40.0D));
		assertFalse(FerricRunRules.seeks(FerricRunRules.SEEK_RADIUS + 0.5D, 10.0D));
		assertFalse(FerricRunRules.seeks(2.0D, FerricRunRules.SEEK_CONE + 5.0D));
		double[] turned = FerricRunRules.turn(1.0D, 0.0D, -1.0D, 0.0D, FerricRunRules.SEEK_TURN);
		assertEquals(FerricRunRules.SEEK_TURN, Math.abs(Math.toDegrees(Math.atan2(turned[1], turned[0]))), 1.0E-6D);
	}

	@Test
	void theRunsPulsesBeginAtTheQuickReleaseWindow() {
		assertFalse(FerricRunRules.runPulseDue(5, 6));
		assertTrue(FerricRunRules.runPulseDue(6, 6));
		assertFalse(FerricRunRules.runPulseDue(10, 6));
		assertTrue(FerricRunRules.runPulseDue(16, 6));
	}
}

package com.vincenthuto.hemomancy.common.entity.boss.endgame;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MycophantImplementationSourceTest {

	@Test
	void oldSavesResumeIdleWithThePhaseFromHealth() {
		// a pre-rebuild save: no intro key, cocoon keys ignored, already past half health
		MycophantSaveRules.Resume old = MycophantSaveRules.resume(false, false, false, 300.0F, 720.0F);
		assertTrue(old.introDone());
		assertTrue(old.splitDone());
		assertEquals(2, old.phase());
		// a fresh boss never loaded before plays its intro
		MycophantSaveRules.Resume fresh = MycophantSaveRules.resume(false, true, false, 720.0F, 720.0F);
		assertFalse(fresh.introDone());
		assertFalse(fresh.splitDone());
		assertEquals(1, fresh.phase());
		// the split flag survives even if healing took her back above half
		MycophantSaveRules.Resume healed = MycophantSaveRules.resume(true, true, true, 500.0F, 720.0F);
		assertTrue(healed.splitDone());
		assertEquals(2, healed.phase());
	}

}
